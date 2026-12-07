package io.github.thepytales.llmhub

import io.github.thepytales.llmhub.data.ChatMessage
import io.github.thepytales.llmhub.data.ToolCall
import io.github.thepytales.llmhub.net.ApiException
import io.github.thepytales.llmhub.net.OpenAiResponses
import io.github.thepytales.llmhub.net.isOpenAi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Chats at OpenAI itself go to the Responses API (`/v1/responses`): its newer models refuse tools together with reasoning on
 * `/chat/completions` („… unterstützt hier keine Werkzeuge“).
 */
class OpenAiResponsesTest {
    private fun obj(s: String) = Json.parseToJsonElement(s).jsonObject

    @Test
    fun recognisesTheOpenAiApi() {
        assertTrue(isOpenAi("https://api.openai.com/v1"))
        assertTrue(isOpenAi("https://api.openai.com/v1/"))
        assertFalse(isOpenAi("https://llm.scads.ai/v1"))
        assertFalse(isOpenAi("https://generativelanguage.googleapis.com/v1beta/openai"))
        assertFalse(isOpenAi("https://api.openai.com.example.org/v1"))
        assertFalse(isOpenAi(""))
    }

    @Test
    fun aWholeToolRoundBecomesResponsesItems() {
        val messages = listOf(
            ChatMessage(role = "system", content = "Du bist Kana."),
            ChatMessage(role = "user", content = "Wie spät ist es?"),
            ChatMessage(role = "assistant", content = "", toolCalls = listOf(ToolCall(id = "call_1", name = "uhrzeit", arguments = ""))),
            ChatMessage(role = "tool", content = "14:05", toolCallId = "call_1", toolName = "uhrzeit"),
            ChatMessage(role = "assistant", content = "Es ist 14:05 Uhr."),
        )
        val tools = Json.parseToJsonElement(
            """[{"type":"function","function":{"name":"uhrzeit","description":"Gibt die Uhrzeit","parameters":{"type":"object","properties":{"zone":{"type":"string"}}}}}]""",
        ) as JsonArray
        val body = OpenAiResponses.body("gpt-6.2-astra", messages, tools, effort = "high", summary = true)

        assertEquals("gpt-6.2-astra", body["model"]!!.jsonPrimitive.content)
        assertEquals("false", body["store"]!!.jsonPrimitive.content, "nichts bleibt bei OpenAI gespeichert")
        assertEquals("high", body["reasoning"]!!.jsonObject["effort"]!!.jsonPrimitive.content)
        assertEquals("auto", body["reasoning"]!!.jsonObject["summary"]!!.jsonPrimitive.content)
        assertNull(body["messages"], "kein Format von /chat/completions")

        val input = body["input"]!!.jsonArray.map { it.jsonObject }
        assertEquals(5, input.size, input.toString())
        assertEquals("system", input[0]["role"]!!.jsonPrimitive.content)
        assertEquals("Wie spät ist es?", input[1]["content"]!!.jsonPrimitive.content)
        // The empty assistant turn is only the call; the arguments are never empty.
        assertEquals("function_call", input[2]["type"]!!.jsonPrimitive.content)
        assertEquals("call_1", input[2]["call_id"]!!.jsonPrimitive.content)
        assertEquals("uhrzeit", input[2]["name"]!!.jsonPrimitive.content)
        assertEquals("{}", input[2]["arguments"]!!.jsonPrimitive.content)
        assertEquals("function_call_output", input[3]["type"]!!.jsonPrimitive.content)
        assertEquals("call_1", input[3]["call_id"]!!.jsonPrimitive.content)
        assertEquals("14:05", input[3]["output"]!!.jsonPrimitive.content)
        // The last answer of the assistant is part of the input again.
        assertEquals("assistant", input[4]["role"]!!.jsonPrimitive.content)
        assertEquals("Es ist 14:05 Uhr.", input[4]["content"]!!.jsonPrimitive.content)

        val tool = body["tools"]!!.jsonArray.single().jsonObject
        assertEquals("function", tool["type"]!!.jsonPrimitive.content)
        assertEquals("uhrzeit", tool["name"]!!.jsonPrimitive.content)
        assertEquals("Gibt die Uhrzeit", tool["description"]!!.jsonPrimitive.content)
        assertEquals("false", tool["strict"]!!.jsonPrimitive.content, "optionale Parameter erlaubt")
        assertTrue("zone" in tool["parameters"]!!.jsonObject["properties"]!!.jsonObject)
        assertEquals("auto", body["tool_choice"]!!.jsonPrimitive.content)
    }

    @Test
    fun theAssistantAnswerAfterAToolStaysInTheInput() {
        val input = OpenAiResponses.input(
            listOf(obj("""{"role":"assistant","content":"Erst nachsehen.","tool_calls":[{"id":"c2","type":"function","function":{"name":"suche","arguments":"{\"q\":\"x\"}"}}]}""")),
        ).map { it.jsonObject }
        assertEquals(listOf("assistant", null), input.map { it["role"]?.jsonPrimitive?.content })
        assertEquals("Erst nachsehen.", input[0]["content"]!!.jsonPrimitive.content)
        assertEquals("{\"q\":\"x\"}", input[1]["arguments"]!!.jsonPrimitive.content)
    }

    @Test
    fun picturesBecomeInputImages() {
        val msg = ChatMessage(role = "user", content = "Was zeigt das Bild?", images = listOf("data:image/png;base64,AAAA"))
        val item = OpenAiResponses.body("gpt-6", listOf(msg), null, null, summary = false)["input"]!!.jsonArray.single().jsonObject
        val parts = item["content"]!!.jsonArray.map { it.jsonObject }
        assertEquals("input_text", parts[0]["type"]!!.jsonPrimitive.content)
        assertEquals("Was zeigt das Bild?", parts[0]["text"]!!.jsonPrimitive.content)
        assertEquals("input_image", parts[1]["type"]!!.jsonPrimitive.content)
        assertEquals("data:image/png;base64,AAAA", parts[1]["image_url"]!!.jsonPrimitive.content)
    }

    @Test
    fun withoutToolsAndThinkingNothingExtraIsSent() {
        val body = OpenAiResponses.body("gpt-6", listOf(ChatMessage(role = "user", content = "Hallo")), null, null, summary = false)
        assertNull(body["reasoning"])
        assertNull(body["tools"])
        assertNull(body["tool_choice"])
    }

    @Test
    fun readsTextReasoningToolCallsAndUsage() {
        val s = OpenAiResponses.Stream()
        listOf(
            """{"type":"response.created","response":{"id":"resp_1"}}""",
            """{"type":"response.output_item.added","output_index":0,"item":{"type":"reasoning","id":"rs_1"}}""",
            """{"type":"response.reasoning_summary_part.added","output_index":0}""",
            """{"type":"response.reasoning_summary_text.delta","output_index":0,"delta":"Ich brauche "}""",
            """{"type":"response.reasoning_summary_text.delta","output_index":0,"delta":"die Uhrzeit."}""",
            """{"type":"response.reasoning_summary_part.added","output_index":0}""",
            """{"type":"response.reasoning_summary_text.delta","output_index":0,"delta":"Also fragen."}""",
            """{"type":"response.output_item.added","output_index":1,"item":{"type":"message","role":"assistant"}}""",
            """{"type":"response.output_text.delta","output_index":1,"delta":"Ich sehe "}""",
            """{"type":"response.output_text.delta","output_index":1,"delta":"nach."}""",
            """{"type":"response.output_item.added","output_index":2,"item":{"type":"function_call","id":"fc_1","call_id":"call_9","name":"uhrzeit","arguments":""}}""",
            """{"type":"response.function_call_arguments.delta","output_index":2,"delta":"{\"zone\":"}""",
            """{"type":"response.function_call_arguments.delta","output_index":2,"delta":"\"Berlin\"}"}""",
            """{"type":"response.output_item.done","output_index":2,"item":{"type":"function_call","id":"fc_1","call_id":"call_9","name":"uhrzeit","arguments":"{\"zone\":\"Berlin\"}"}}""",
            """{"type":"response.completed","response":{"status":"completed","usage":{"input_tokens":120,"output_tokens":45}}}""",
        ).forEach { s.accept(obj(it)) }

        assertEquals("Ich sehe nach.", s.content.toString())
        assertEquals("Ich brauche die Uhrzeit.\n\nAlso fragen.", s.reasoning.toString())
        assertEquals(listOf(ToolCall(id = "call_9", name = "uhrzeit", arguments = "{\"zone\":\"Berlin\"}")), s.toolCalls)
        assertEquals("tool_calls", s.finishReason)
        assertEquals(120, s.usage!!.prompt)
        assertEquals(45, s.usage!!.completion)
    }

    @Test
    fun twoCallsInOneAnswerStayApart() {
        val s = OpenAiResponses.Stream()
        listOf(
            """{"type":"response.output_item.added","output_index":0,"item":{"type":"function_call","call_id":"a","name":"eins","arguments":""}}""",
            """{"type":"response.output_item.added","output_index":1,"item":{"type":"function_call","call_id":"b","name":"zwei","arguments":""}}""",
            """{"type":"response.function_call_arguments.delta","output_index":0,"delta":"{}"}""",
            """{"type":"response.function_call_arguments.delta","output_index":1,"delta":"{\"n\":2}"}""",
        ).forEach { s.accept(obj(it)) }
        assertEquals(listOf("a" to "{}", "b" to "{\"n\":2}"), s.toolCalls.map { it.id to it.arguments })
        assertEquals(listOf("eins", "zwei"), s.toolCalls.map { it.name })
    }

    @Test
    fun aCutAnswerIsMarkedAsTooLong() {
        val s = OpenAiResponses.Stream()
        s.accept(obj("""{"type":"response.output_text.delta","output_index":0,"delta":"Halb"}"""))
        s.accept(obj("""{"type":"response.incomplete","response":{"status":"incomplete","incomplete_details":{"reason":"max_output_tokens"},"usage":{"input_tokens":5,"output_tokens":9}}}"""))
        assertEquals("length", s.finishReason)
        assertEquals("stop", OpenAiResponses.Stream().finishReason)
    }

    @Test
    fun errorsInTheStreamEndTheAnswer() {
        val e = assertFailsWith<ApiException> {
            OpenAiResponses.Stream().accept(obj("""{"type":"error","code":"server_error","message":"Etwas ging schief"}"""))
        }
        assertEquals("Etwas ging schief", e.message)
        val f = assertFailsWith<ApiException> {
            OpenAiResponses.Stream().accept(obj("""{"type":"response.failed","response":{"error":{"code":"x","message":"Modell überlastet"}}}"""))
        }
        assertEquals("Modell überlastet", f.message)
    }

    @Test
    fun unknownEventsAreIgnored() {
        val s = OpenAiResponses.Stream()
        s.accept(obj("""{"type":"response.web_search_call.in_progress","output_index":0}"""))
        s.accept(JsonObject(emptyMap()))
        assertEquals("", s.content.toString())
        assertTrue(s.toolCalls.isEmpty())
    }
}
