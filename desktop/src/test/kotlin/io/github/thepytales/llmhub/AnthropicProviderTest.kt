package io.github.thepytales.llmhub

import io.github.thepytales.llmhub.net.isAnthropic
import io.github.thepytales.llmhub.net.modelsPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Claude API of Anthropic as a further OpenAI-compatible provider (https://api.anthropic.com/v1/). */
class AnthropicProviderTest {
    @Test
    fun recognisesTheClaudeApi() {
        assertTrue(isAnthropic("https://api.anthropic.com/v1/"))
        assertTrue(isAnthropic("https://api.anthropic.com/v1"))
        assertFalse(isAnthropic("https://generativelanguage.googleapis.com/v1beta/openai"))
        assertFalse(isAnthropic("https://llm.scads.ai/v1"))
        assertFalse(isAnthropic("https://anthropic.com.example.org/v1"))
        assertFalse(isAnthropic(""))
    }

    @Test
    fun asksAnthropicForTheWholeModelList() {
        assertEquals("/models?limit=1000", modelsPath("https://api.anthropic.com/v1/"))
        assertEquals("/models", modelsPath("https://llm.scads.ai/v1"))
    }
}
