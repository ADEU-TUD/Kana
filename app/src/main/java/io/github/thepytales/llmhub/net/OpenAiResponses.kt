package io.github.thepytales.llmhub.net

import io.github.thepytales.llmhub.data.ChatMessage
import io.github.thepytales.llmhub.data.ToolCall
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** True for the API of OpenAI itself (https://api.openai.com/v1): its chats go to the Responses API. */
internal fun isOpenAi(baseUrl: String): Boolean = baseUrl.toHttpUrlOrNull()?.host == "api.openai.com"

/**
 * The Responses API of OpenAI (`POST /v1/responses`). Its newer models (GPT-6 and later) only call tools while they think
 * there; on `/chat/completions` they refuse tools together with reasoning ("Function tools with reasoning_effort are not
 * supported … Please use /v1/responses instead"), and Kana would answer without tools. The messages are the same as for
 * `/chat/completions` ([toApiJson]); this object turns them into Responses items and reads the streamed events back.
 */
object OpenAiResponses {
    /**
     * Request body. [effort]: reasoning effort (none, low, medium, high), null for the model's default; [summary]: ask for
     * the summary of the reasoning (shown as „Gedankengang“; needs a verified organization at OpenAI).
     */
    fun body(model: String, messages: List<ChatMessage>, tools: JsonArray?, effort: String?, summary: Boolean): JsonObject = buildJsonObject {
        put("model", model)
        put("stream", true)
        // Nothing stays at OpenAI beyond the request (the app keeps the chat itself).
        put("store", false)
        if (effort != null || summary) putJsonObject("reasoning") {
            effort?.let { put("effort", it) }
            if (summary) put("summary", "auto")
        }
        put("input", input(messages.map { it.toApiJson() as JsonObject }))
        if (tools != null && tools.isNotEmpty()) {
            put("tools", tools(tools))
            put("tool_choice", "auto")
        }
    }

    /** Chat messages (format of `/chat/completions`) as input items of the Responses API. */
    fun input(messages: List<JsonObject>): JsonArray = buildJsonArray {
        messages.forEach { m ->
            when (val role = m.str("role")) {
                "tool" -> add(buildJsonObject {
                    put("type", "function_call_output")
                    put("call_id", m.str("tool_call_id").orEmpty())
                    put("output", text(m["content"]))
                })
                "assistant" -> {
                    val content = text(m["content"])
                    if (content.isNotEmpty()) add(buildJsonObject {
                        put("role", "assistant")
                        put("content", content)
                    })
                    (m["tool_calls"] as? JsonArray)?.forEach { el ->
                        val tc = el as? JsonObject ?: return@forEach
                        val fn = tc["function"] as? JsonObject
                        add(buildJsonObject {
                            put("type", "function_call")
                            put("call_id", tc.str("id").orEmpty())
                            put("name", fn?.str("name").orEmpty())
                            put("arguments", fn?.str("arguments")?.ifBlank { null } ?: "{}")
                        })
                    }
                }
                else -> add(buildJsonObject {
                    put("role", role ?: "user")
                    when (val content = m["content"]) {
                        is JsonArray -> put("content", buildJsonArray {
                            content.forEach { part -> part(part as? JsonObject)?.let { add(it) } }
                        })
                        else -> put("content", text(content))
                    }
                })
            }
        }
    }

    /** Tools in the format of `/chat/completions` (`{type, function: {name, …}}`) as Responses tools (flat). */
    fun tools(tools: JsonArray): JsonArray = buildJsonArray {
        tools.forEach { el ->
            val t = el as? JsonObject ?: return@forEach
            val fn = t["function"] as? JsonObject ?: return@forEach
            add(buildJsonObject {
                put("type", "function")
                put("name", fn.str("name").orEmpty())
                fn.str("description")?.let { put("description", it) }
                put("parameters", fn["parameters"] ?: buildJsonObject { put("type", "object") })
                // The Responses API validates strictly by default: every property required, no further ones – Kana's
                // tools have optional parameters.
                put("strict", false)
            })
        }
    }

    private fun part(p: JsonObject?): JsonObject? = when (p?.str("type")) {
        "text" -> buildJsonObject { put("type", "input_text"); put("text", p.str("text").orEmpty()) }
        "image_url" -> {
            val url = (p["image_url"] as? JsonObject)?.str("url") ?: p.str("image_url")
            url?.let { buildJsonObject { put("type", "input_image"); put("image_url", it) } }
        }
        else -> null
    }

    private fun text(e: JsonElement?): String = when (e) {
        null, is JsonNull -> ""
        is JsonPrimitive -> e.contentOrNull.orEmpty()
        is JsonArray -> e.mapNotNull { (it as? JsonObject)?.str("text") }.joinToString("\n")
        is JsonObject -> e.toString()
    }

    /** Collects the streamed events of one answer (`data:` lines of the event stream, each a JSON object with `type`). */
    class Stream {
        val content = StringBuilder()
        val reasoning = StringBuilder()
        private val calls = sortedMapOf<Int, Call>()
        var usage: TokenUsage? = null
            private set
        private var incomplete: String? = null

        private class Call(var callId: String, val name: StringBuilder = StringBuilder(), val arguments: StringBuilder = StringBuilder())

        /** Takes one event; an error event ends the answer with an [ApiException]. */
        fun accept(event: JsonObject) {
            val index = event.str("output_index")?.toIntOrNull()
            when (event.str("type")) {
                "response.output_text.delta" -> content.append(event.str("delta").orEmpty())
                "response.reasoning_summary_text.delta" -> reasoning.append(event.str("delta").orEmpty())
                // A new part of the summary starts on a line of its own.
                "response.reasoning_summary_part.added" -> if (reasoning.isNotEmpty()) reasoning.append("\n\n")
                "response.output_item.added", "response.output_item.done" -> {
                    val item = event["item"] as? JsonObject ?: return
                    if (item.str("type") != "function_call") return
                    val call = calls.getOrPut(index ?: calls.size) { Call(item.str("call_id").orEmpty()) }
                    item.str("call_id")?.takeIf { it.isNotEmpty() }?.let { call.callId = it }
                    item.str("name")?.takeIf { it.isNotEmpty() }?.let { call.name.setLength(0); call.name.append(it) }
                    // At the end the item holds the whole arguments: they replace what the deltas gave.
                    if (event.str("type") == "response.output_item.done") item.str("arguments")?.let { call.arguments.setLength(0); call.arguments.append(it) }
                }
                "response.function_call_arguments.delta" -> calls[index ?: return]?.arguments?.append(event.str("delta").orEmpty())
                "response.function_call_arguments.done" -> calls[index ?: return]?.let { c ->
                    event.str("arguments")?.let { c.arguments.setLength(0); c.arguments.append(it) }
                }
                "response.completed", "response.incomplete" -> {
                    val r = event["response"] as? JsonObject
                    ((r?.get("usage")) as? JsonObject)?.let { u ->
                        val input = u.str("input_tokens")?.toLongOrNull()
                        val output = u.str("output_tokens")?.toLongOrNull()
                        if (input != null || output != null) usage = TokenUsage(input ?: 0, output ?: 0)
                    }
                    if (event.str("type") == "response.incomplete") {
                        incomplete = ((r?.get("incomplete_details")) as? JsonObject)?.str("reason") ?: "incomplete"
                    }
                }
                "response.failed" -> {
                    val err = ((event["response"] as? JsonObject)?.get("error")) as? JsonObject
                    throw ApiException(500, err?.str("message") ?: "Antwort fehlgeschlagen")
                }
                "error" -> {
                    val msg = event.str("message") ?: ((event["error"] as? JsonObject)?.str("message")) ?: event.toString()
                    throw ApiException(500, msg)
                }
            }
        }

        val toolCalls: List<ToolCall>
            get() = calls.entries.map { (i, c) -> ToolCall(id = c.callId.ifEmpty { "call_$i" }, name = c.name.toString(), arguments = c.arguments.toString()) }

        /** As `finish_reason` of `/chat/completions`: „length“ when the answer hit the token limit. */
        val finishReason: String
            get() = when {
                incomplete == "max_output_tokens" -> "length"
                incomplete != null -> incomplete!!
                calls.isNotEmpty() -> "tool_calls"
                else -> "stop"
            }
    }

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
}
