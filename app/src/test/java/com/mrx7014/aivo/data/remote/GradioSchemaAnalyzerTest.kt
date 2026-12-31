package com.mrx7014.aivo.data.remote

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GradioSchemaAnalyzerTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun acceptsCleanChatEndpointFromGradioInfo() {
        val infoJson = """
            {
              "named_endpoints": {
                "/chat": {
                  "api_visibility": "public",
                  "parameters": [
                    {
                      "parameter_name": "message",
                      "component": "Textbox",
                      "python_type": {"type": "str"},
                      "parameter_has_default": false
                    },
                    {
                      "parameter_name": "system_prompt",
                      "component": "Textbox",
                      "python_type": {"type": "str"},
                      "parameter_has_default": true,
                      "parameter_default": "You are helpful"
                    },
                    {
                      "parameter_name": "temperature",
                      "component": "Slider",
                      "python_type": {"type": "float"},
                      "parameter_has_default": true,
                      "parameter_default": 0.7
                    }
                  ],
                  "returns": [
                    {
                      "component": "Markdown",
                      "python_type": {"type": "str"}
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val spec = GradioSchemaAnalyzer.analyzeInfoJson(infoJson, "/gradio_api", json)
        assertNotNull(spec)
        assertEquals("/chat", spec?.endpointName)
        assertEquals(0, spec?.promptParamIndex)
        assertEquals(3, spec?.parameters?.size)
    }

    @Test
    fun rejectsAmbiguousEndpointWithUnmappedRequiredParameter() {
        val infoJson = """
            {
              "named_endpoints": {
                "/predict": {
                  "api_visibility": "public",
                  "parameters": [
                    {
                      "parameter_name": "prompt",
                      "component": "Textbox",
                      "python_type": {"type": "str"},
                      "parameter_has_default": false
                    },
                    {
                      "parameter_name": "target_language_code",
                      "component": "Dropdown",
                      "python_type": {"type": "str"},
                      "parameter_has_default": false
                    }
                  ],
                  "returns": [
                    {
                      "component": "Textbox",
                      "python_type": {"type": "str"}
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val spec = GradioSchemaAnalyzer.analyzeInfoJson(infoJson, "/gradio_api", json)
        assertNull("Ambiguous non-default parameter must not be guessed", spec)
    }

    @Test
    fun rejectsImageGenerationEndpointReturningNonText() {
        val infoJson = """
            {
              "named_endpoints": {
                "/infer": {
                  "api_visibility": "public",
                  "parameters": [
                    {
                      "parameter_name": "prompt",
                      "component": "Textbox",
                      "python_type": {"type": "str"},
                      "parameter_has_default": false
                    }
                  ],
                  "returns": [
                    {
                      "component": "Image",
                      "python_type": {"type": "filepath"}
                    }
                  ]
                }
              }
            }
        """.trimIndent()

        val spec = GradioSchemaAnalyzer.analyzeInfoJson(infoJson, "/gradio_api", json)
        assertNull("Image-only output must fall back to WebView", spec)
    }

    @Test
    fun acceptsChatEndpointFromConfigJson() {
        val configJson = """
            {
              "api_prefix": "/gradio_api",
              "components": [
                {"id": 1, "type": "textbox", "props": {"label": "Message"}},
                {"id": 2, "type": "chatbot", "props": {"label": "Chat", "type": "messages"}}
              ],
              "dependencies": [
                {
                  "api_name": "respond",
                  "show_api": true,
                  "inputs": [1, 2],
                  "outputs": [2]
                }
              ]
            }
        """.trimIndent()

        val spec = GradioSchemaAnalyzer.analyzeConfigJson(configJson, "/gradio_api", json)
        assertNotNull(spec)
        assertEquals("/respond", spec?.endpointName)
        assertEquals(0, spec?.promptParamIndex)
        assertEquals(1, spec?.historyParamIndex)
        assertTrue(spec?.outputIsChatbot == true)
    }
}
