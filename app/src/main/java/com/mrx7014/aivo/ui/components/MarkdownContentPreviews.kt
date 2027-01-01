package com.mrx7014.aivo.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.ui.theme.AivoTheme

private const val D = "$"

private val sampleCodeAndMathMarkdown = """
### Quadratic Formula — الصيغة التربيعية

For any ${D}a \neq 0${D}, the roots of ${D}ax^2 + bx + c = 0${D} are given by:

${D}${D}
x = \frac{-b \pm \sqrt{b^2 - 4ac}}{2a}
${D}${D}

And the Euler sum with matrix notation:

\[
\sum_{k=1}^{n} k^2 = \frac{n(n+1)(2n+1)}{6}, \quad A = \begin{pmatrix} 1 & 0 \\ 0 & 1 \end{pmatrix}
\]

Prices stay literal: this coffee costs ${D}5 and the sandwich is ${D}10 (between ${D}5-${D}10), and shell vars like `${D}HOME` or `${D}1` remain code.

```kotlin
// Highlighted Kotlin block (LTR even in Arabic RTL)
@Composable
fun Greeting(name: String, count: Int = 42) {
    val label = "Hello, ${D}name!"
    println(label)
}
```

```bash
#!/usr/bin/env bash
export MODEL_DIR="${D}HOME/models"
echo "Running step ${D}1" --verbose
```

Malformed LaTeX falls back cleanly: ${D}\frac{1${D} and:

${D}${D}
\begin{pmatrix} 1 & 2
${D}${D}
""".trimIndent()

@Composable
private fun PreviewMarkdownCanvas(
    themeMode: ThemeMode,
    uncensored: Boolean = false,
    fontScale: Float = 1.0f
) {
    AivoTheme(
        themeMode = themeMode,
        dynamicColor = false,
        uncensoredMode = uncensored,
        fontScale = fontScale
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            MarkdownText(
                markdown = sampleCodeAndMathMarkdown,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            )
        }
    }
}

@Preview(name = "Code & Math Narrow Light", widthDp = 360, heightDp = 900)
@Composable
private fun PreviewCodeAndMathLight() {
    PreviewMarkdownCanvas(themeMode = ThemeMode.LIGHT)
}

@Preview(name = "Code & Math Dark 1.5x", widthDp = 360, heightDp = 900, fontScale = 1.5f)
@Composable
private fun PreviewCodeAndMathDarkLargeFont() {
    PreviewMarkdownCanvas(themeMode = ThemeMode.DARK, fontScale = 1.5f)
}

@Preview(name = "Code & Math Arabic RTL AMOLED", widthDp = 360, heightDp = 900, locale = "ar")
@Composable
private fun PreviewCodeAndMathArabicAmoled() {
    PreviewMarkdownCanvas(themeMode = ThemeMode.AMOLED)
}

@Preview(name = "Code & Math Uncensored Wide", widthDp = 840, heightDp = 700)
@Composable
private fun PreviewCodeAndMathUncensoredWide() {
    PreviewMarkdownCanvas(themeMode = ThemeMode.DARK, uncensored = true)
}
