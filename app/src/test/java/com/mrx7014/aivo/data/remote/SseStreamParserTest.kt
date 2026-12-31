package com.mrx7014.aivo.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SseStreamParserTest {

    @Test
    fun parsesContentAndReasoningDeltas() {
        val line = """data: {"choices":[{"delta":{"content":"مرحبا","reasoning_content":"step 1"},"finish_reason":null}]}"""
        val parsed = SseStreamParser.parseLine(line) as SseParsedEvent.Delta
        assertEquals("مرحبا", parsed.content)
        assertEquals("step 1", parsed.reasoning)
    }

    @Test
    fun parsesDoneAndIgnoresComments() {
        assertEquals(SseParsedEvent.Ignore, SseStreamParser.parseLine(": keep-alive"))
        assertEquals(SseParsedEvent.Ignore, SseStreamParser.parseLine(""))
        assertEquals(SseParsedEvent.Done, SseStreamParser.parseLine("data: [DONE]"))
    }

    @Test
    fun parsesErrorEvent() {
        val line = """data: {"error":{"message":"Rate limit exceeded"}}"""
        val parsed = SseStreamParser.parseLine(line) as SseParsedEvent.Error
        assertEquals("Rate limit exceeded", parsed.message)
    }

    @Test
    fun accumulatesFragmentedToolCalls() {
        val acc = ToolCallAccumulator()
        val chunk1 = SseStreamParser.parseLine(
            """data: {"choices":[{"delta":{"tool_calls":[{"index":0,"id":"call_1","function":{"name":"calculator","arguments":"{\"expr\":"}}]}}]}"""
        ) as SseParsedEvent.Delta
        val chunk2 = SseStreamParser.parseLine(
            """data: {"choices":[{"delta":{"tool_calls":[{"index":0,"function":{"arguments":"\"2+2\"}"}}]}}]}"""
        ) as SseParsedEvent.Delta

        chunk1.toolCallDeltas.forEach { acc.append(it) }
        chunk2.toolCallDeltas.forEach { acc.append(it) }

        val built = acc.buildList()
        assertEquals(1, built.size)
        assertEquals("call_1", built[0].id)
        assertEquals("calculator", built[0].name)
        assertEquals("""{"expr":"2+2"}""", built[0].arguments.toString())
    }

    @Test
    fun thinkTagSplitterHandlesSplitBoundariesAcrossChunks() {
        val splitter = ThinkTagSplitter()
        val visible = StringBuilder()
        val reasoning = StringBuilder()

        val chunks = listOf("Hi <th", "ink>secret plan", "ning</thi", "nk> Answer!")
        for (c in chunks) {
            val res = splitter.push(c)
            visible.append(res.visible)
            reasoning.append(res.reasoning)
        }
        val tail = splitter.flush()
        visible.append(tail.visible)
        reasoning.append(tail.reasoning)

        assertEquals("Hi  Answer!", visible.toString())
        assertEquals("secret planning", reasoning.toString())
    }

    @Test
    fun parseErrorMessageExtractsJsonOrFallsBack() {
        assertEquals(
            "Invalid API key",
            SseStreamParser.parseErrorMessage("""{"error":{"message":"Invalid API key"}}""", 401)
        )
        assertTrue(SseStreamParser.parseErrorMessage("plain failure", 502).contains("HTTP 502"))
    }

    @Test
    fun parsesQueueStatusFrameFromDarkc0deStream() {
        val line = """data: {"queue_status": {"state": "processing", "position": 2}}"""
        val parsed = SseStreamParser.parseLine(line) as SseParsedEvent.QueueStatus
        assertEquals("processing", parsed.state)
        assertEquals(2, parsed.position)
    }

    @Test
    fun parsesOpenRouterUrlCitationAnnotationsAndTopLevelCitations() {
        val line = """data: {"choices":[{"delta":{"content":"Answer","annotations":[{"type":"url_citation","url_citation":{"url":"https://openrouter.ai/docs","title":"OpenRouter Docs"}}]}}],"citations":["https://openrouter.ai/docs/","https://kotlinlang.org"]}"""
        val parsed = SseStreamParser.parseLine(line) as SseParsedEvent.Delta
        assertEquals("Answer", parsed.content)
        assertEquals(2, parsed.urlCitations.size)
        assertEquals("OpenRouter Docs", parsed.urlCitations[0].title)
        assertEquals("https://openrouter.ai/docs", parsed.urlCitations[0].url)
        assertEquals("https://kotlinlang.org", parsed.urlCitations[1].url)
    }
}
