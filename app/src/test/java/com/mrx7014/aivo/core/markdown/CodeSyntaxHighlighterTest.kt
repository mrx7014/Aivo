package com.mrx7014.aivo.core.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CodeSyntaxHighlighterTest {

    @Before
    fun setUp() {
        CodeSyntaxHighlighter.clearCache()
    }

    @Test
    fun normalizesAllRequiredLanguagesAndAliases() {
        assertEquals(CodeLanguage.KOTLIN, CodeSyntaxHighlighter.normalizeLanguage("kt"))
        assertEquals(CodeLanguage.KOTLIN, CodeSyntaxHighlighter.normalizeLanguage("kotlin"))
        assertEquals(CodeLanguage.JAVA, CodeSyntaxHighlighter.normalizeLanguage("Java"))
        assertEquals(CodeLanguage.PYTHON, CodeSyntaxHighlighter.normalizeLanguage("py"))
        assertEquals(CodeLanguage.BASH, CodeSyntaxHighlighter.normalizeLanguage("bash"))
        assertEquals(CodeLanguage.BASH, CodeSyntaxHighlighter.normalizeLanguage("sh"))
        assertEquals(CodeLanguage.JAVASCRIPT, CodeSyntaxHighlighter.normalizeLanguage("js"))
        assertEquals(CodeLanguage.TYPESCRIPT, CodeSyntaxHighlighter.normalizeLanguage("tsx"))
        assertEquals(CodeLanguage.JSON, CodeSyntaxHighlighter.normalizeLanguage("json"))
        assertEquals(CodeLanguage.XML, CodeSyntaxHighlighter.normalizeLanguage("xml"))
        assertEquals(CodeLanguage.XML, CodeSyntaxHighlighter.normalizeLanguage("html"))
        assertEquals(CodeLanguage.C, CodeSyntaxHighlighter.normalizeLanguage("c"))
        assertEquals(CodeLanguage.CPP, CodeSyntaxHighlighter.normalizeLanguage("c++"))
        assertEquals(CodeLanguage.SQL, CodeSyntaxHighlighter.normalizeLanguage("sql"))
        assertEquals(CodeLanguage.YAML, CodeSyntaxHighlighter.normalizeLanguage("yml"))
    }

    @Test
    fun highlightsKotlinJavaPythonBashJsTsJsonXmlCppSqlYaml() {
        val samples = listOf(
            "kotlin" to "@Composable fun greet(n: Int = 7) { val s = \"hi\" // ok\n }",
            "java" to "public class Foo { int x = 42; String s = \"bar\"; /* c */ }",
            "python" to "@dataclass\ndef run(x: int = 3):\n    # comment\n    return f\"ok {x}\"",
            "bash" to "#!/bin/bash\nexport PATH=\"\$HOME/bin\"\necho --flag 123",
            "javascript" to "const fn = async (x) => { return `val ${'$'}{x}` + 99; };",
            "typescript" to "interface User { readonly id: number; name: string; }",
            "json" to "{\"enabled\": true, \"count\": 10, \"name\": \"Aivo\"}",
            "xml" to "<!-- note --><manifest package=\"com.aivo\"><uses-permission /></manifest>",
            "cpp" to "#include <vector>\nint main() { std::vector<int> v = {1, 2}; return 0; }",
            "c" to "#define MAX 100\nint add(int a, int b) { return a + b; }",
            "sql" to "SELECT id, name FROM chats WHERE count >= 5 -- active\nORDER BY id DESC;",
            "yaml" to "# config\nname: \"aivo\"\nretries: 3\nenabled: true"
        )

        for ((lang, code) in samples) {
            val tokens = CodeSyntaxHighlighter.tokenize(code, CodeSyntaxHighlighter.normalizeLanguage(lang))
            assertTrue("Expected syntax tokens for $lang", tokens.isNotEmpty())
            val annotated = CodeSyntaxHighlighter.highlight(code, lang, CodeHighlightPalette.Dark)
            assertEquals(code, annotated.text)
            assertTrue("Expected span styles for $lang", annotated.spanStyles.isNotEmpty())
        }
    }

    @Test
    fun cachesFinishedBlocksAcrossCallsAndSeparatesByPalette() {
        val code = "val answer = 42"
        val firstDark = CodeSyntaxHighlighter.highlight(code, "kotlin", CodeHighlightPalette.Dark)
        val cachedDark = CodeSyntaxHighlighter.getCached(code, "kotlin", CodeHighlightPalette.Dark)
        assertNotNull(cachedDark)
        assertSame(firstDark, cachedDark)

        val light = CodeSyntaxHighlighter.highlight(code, "kotlin", CodeHighlightPalette.Light)
        val amoled = CodeSyntaxHighlighter.highlight(code, "kotlin", CodeHighlightPalette.Amoled)
        val uncensored = CodeSyntaxHighlighter.highlight(code, "kotlin", CodeHighlightPalette.Uncensored)
        assertEquals(code, light.text)
        assertEquals(code, amoled.text)
        assertEquals(code, uncensored.text)
        assertTrue(CodeHighlightPalette.Light.keyword != CodeHighlightPalette.Uncensored.keyword)
        assertTrue(CodeHighlightPalette.Amoled.background != CodeHighlightPalette.Dark.background)
    }

    @Test
    fun bashShellVariablesAreTokenizedWithoutCrashing() {
        val bash = "echo \$HOME \${USER} \$1 \$@"
        val tokens = CodeSyntaxHighlighter.tokenize(bash, CodeLanguage.BASH)
        assertTrue(tokens.any { it.type == SyntaxTokenType.PROPERTY })
    }
}
