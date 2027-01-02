package com.mrx7014.aivo.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CodePreviewSandboxTest {

    @Test
    fun injectsStrictOfflineCspIntoFullHtmlAndSvgDocuments() {
        val fullHtml = "<!doctype html><html><head><title>Test</title></head><body><h1>Hi</h1></body></html>"
        val sandboxedHtml = buildSandboxedHtml("html", fullHtml, darkMode = true)
        assertTrue(sandboxedHtml.contains("Content-Security-Policy"))
        assertTrue(sandboxedHtml.contains("default-src 'none'"))
        assertTrue(sandboxedHtml.contains("connect-src 'none'"))

        val svg = "<svg viewBox=\"0 0 100 100\"><circle cx=\"50\" cy=\"50\" r=\"40\"/></svg>"
        val sandboxedSvg = buildSandboxedHtml("svg", svg, darkMode = false)
        assertTrue(sandboxedSvg.contains("Content-Security-Policy"))
        assertTrue(sandboxedSvg.contains("<circle"))
    }

    @Test
    fun detectsStandaloneRawHtmlAndSvgRepliesButSkipsFencedReplies() {
        val rawSvg = "Here is the icon:\n<svg width=\"24\" height=\"24\"><rect width=\"24\" height=\"24\"/></svg>"
        val detectedSvg = extractStandalonePreviewableReply(rawSvg)
        assertNotNull(detectedSvg)
        assertEquals("svg", detectedSvg?.first)
        assertTrue(detectedSvg?.second?.startsWith("<svg") == true)

        val rawHtml = "<!doctype html><html><body>Hello</body></html>"
        val detectedHtml = extractStandalonePreviewableReply(rawHtml)
        assertNotNull(detectedHtml)
        assertEquals("html", detectedHtml?.first)

        val fenced = "```html\n<div>Hi</div>\n```"
        assertNull(extractStandalonePreviewableReply(fenced))
        assertNull(extractStandalonePreviewableReply("Normal text reply"))
    }
}
