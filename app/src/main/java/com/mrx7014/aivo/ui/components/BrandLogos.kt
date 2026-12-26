package com.mrx7014.aivo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrx7014.aivo.domain.model.ProviderPreset

private enum class BrandFamily {
    NVIDIA,
    OPENROUTER,
    GROQ,
    GOOGLE_GEMINI,
    OPENAI,
    QWEN,
    ZHIPU_GLM,
    META_LLAMA,
    DEEPSEEK,
    MISTRAL,
    ANTHROPIC,
    PARTICLE,
    PRIME_INTELLECT,
    SCALEDOWN,
    LIQUID,
    STARCODER,
    CUSTOM
}

private fun resolveModelBrand(modelId: String, providerPreset: ProviderPreset): BrandFamily {
    val lower = modelId.lowercase()
    return when {
        lower.startsWith("openrouter/") -> BrandFamily.OPENROUTER
        lower.contains("nvidia") || lower.contains("nemotron") -> BrandFamily.NVIDIA
        lower.contains("google") || lower.contains("gemini") || lower.contains("gemma") -> BrandFamily.GOOGLE_GEMINI
        lower.contains("openai") || lower.contains("gpt") -> BrandFamily.OPENAI
        lower.contains("qwen") -> BrandFamily.QWEN
        lower.contains("z-ai") || lower.contains("glm") || lower.contains("zhipu") -> BrandFamily.ZHIPU_GLM
        lower.contains("llama") || lower.contains("meta") -> BrandFamily.META_LLAMA
        lower.contains("deepseek") -> BrandFamily.DEEPSEEK
        lower.contains("mistral") || lower.contains("mixtral") || lower.contains("codestral") -> BrandFamily.MISTRAL
        lower.contains("anthropic") || lower.contains("claude") -> BrandFamily.ANTHROPIC
        lower.contains("particle") -> BrandFamily.PARTICLE
        lower.contains("prime-intellect") || lower.contains("intellect") -> BrandFamily.PRIME_INTELLECT
        lower.contains("scaledown") -> BrandFamily.SCALEDOWN
        lower.contains("liquid") || lower.contains("lfm") -> BrandFamily.LIQUID
        lower.contains("bigcode") || lower.contains("starcoder") -> BrandFamily.STARCODER
        else -> presetToBrand(providerPreset)
    }
}

private fun presetToBrand(preset: ProviderPreset): BrandFamily = when (preset) {
    ProviderPreset.NVIDIA -> BrandFamily.NVIDIA
    ProviderPreset.OPENROUTER -> BrandFamily.OPENROUTER
    ProviderPreset.GROQ -> BrandFamily.GROQ
    ProviderPreset.GOOGLE -> BrandFamily.GOOGLE_GEMINI
    ProviderPreset.CUSTOM -> BrandFamily.CUSTOM
}

/**
 * Crisp vector logo badge for an AI provider (NVIDIA, OpenRouter, Groq, Google, Custom).
 */
@Composable
fun ProviderLogoBadge(
    preset: ProviderPreset,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    BrandEmblem(
        brand = presetToBrand(preset),
        size = size,
        modifier = modifier
    )
}

/**
 * Crisp vector logo badge for any model card based on the model family and provider preset.
 */
@Composable
fun ModelBrandLogo(
    modelId: String,
    providerPreset: ProviderPreset,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    BrandEmblem(
        brand = resolveModelBrand(modelId, providerPreset),
        size = size,
        modifier = modifier
    )
}

@Composable
private fun BrandEmblem(
    brand: BrandFamily,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val corner = (size.value * 0.28f).dp
    val shape = RoundedCornerShape(corner)
    val gradient = when (brand) {
        BrandFamily.NVIDIA -> listOf(Color(0xFF1A3300), Color(0xFF76B900))
        BrandFamily.OPENROUTER -> listOf(Color(0xFF312E81), Color(0xFF6366F1))
        BrandFamily.GROQ -> listOf(Color(0xFF9A1D0B), Color(0xFFF55036))
        BrandFamily.GOOGLE_GEMINI -> listOf(Color(0xFF1E3A8A), Color(0xFF4285F4), Color(0xFF8B5CF6))
        BrandFamily.OPENAI -> listOf(Color(0xFF064E3B), Color(0xFF10A37F))
        BrandFamily.QWEN -> listOf(Color(0xFF4C1D95), Color(0xFF8B5CF6))
        BrandFamily.ZHIPU_GLM -> listOf(Color(0xFF1E3A8A), Color(0xFF3B82F6))
        BrandFamily.META_LLAMA -> listOf(Color(0xFF063A96), Color(0xFF0866FF))
        BrandFamily.DEEPSEEK -> listOf(Color(0xFF1D4ED8), Color(0xFF38BDF8))
        BrandFamily.MISTRAL -> listOf(Color(0xFFB45309), Color(0xFFF97316))
        BrandFamily.ANTHROPIC -> listOf(Color(0xFF7C2D12), Color(0xFFD97757))
        BrandFamily.PARTICLE -> listOf(Color(0xFF0C4A6E), Color(0xFF0EA5E9))
        BrandFamily.PRIME_INTELLECT -> listOf(Color(0xFF581C87), Color(0xFFC026D3))
        BrandFamily.SCALEDOWN -> listOf(Color(0xFF115E59), Color(0xFF14B8A6))
        BrandFamily.LIQUID -> listOf(Color(0xFF0369A1), Color(0xFF22D3EE))
        BrandFamily.STARCODER -> listOf(Color(0xFF713F12), Color(0xFFEAB308))
        BrandFamily.CUSTOM -> listOf(Color(0xFF134E4A), Color(0xFF0D9488))
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(gradient))
            .border(0.8.dp, Color.White.copy(alpha = 0.22f), shape)
    ) {
        when (brand) {
            BrandFamily.NVIDIA -> Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val rx = this.size.width * 0.34f
                val ry = this.size.height * 0.24f
                val stroke = Stroke(width = this.size.width * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val eye = Path().apply {
                    moveTo(cx - rx, cy)
                    quadraticTo(cx, cy - ry * 1.6f, cx + rx, cy)
                    quadraticTo(cx, cy + ry * 1.6f, cx - rx, cy)
                }
                drawPath(eye, color = Color.White, style = stroke)
                drawCircle(color = Color.White, radius = this.size.width * 0.11f, center = Offset(cx, cy))
            }

            BrandFamily.OPENROUTER -> Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val p1 = Path().apply {
                    moveTo(w * 0.22f, h * 0.50f)
                    lineTo(w * 0.46f, h * 0.50f)
                    lineTo(w * 0.74f, h * 0.30f)
                }
                val p2 = Path().apply {
                    moveTo(w * 0.46f, h * 0.50f)
                    lineTo(w * 0.74f, h * 0.70f)
                }
                drawPath(p1, color = Color.White, style = stroke)
                drawPath(p2, color = Color.White.copy(alpha = 0.85f), style = stroke)
                drawCircle(color = Color.White, radius = w * 0.08f, center = Offset(w * 0.75f, h * 0.30f))
                drawCircle(color = Color(0xFFC7D2FE), radius = w * 0.08f, center = Offset(w * 0.75f, h * 0.70f))
            }

            BrandFamily.GROQ -> Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val bolt = Path().apply {
                    moveTo(w * 0.58f, h * 0.18f)
                    lineTo(w * 0.30f, h * 0.54f)
                    lineTo(w * 0.50f, h * 0.54f)
                    lineTo(w * 0.42f, h * 0.82f)
                    lineTo(w * 0.70f, h * 0.46f)
                    lineTo(w * 0.50f, h * 0.46f)
                    close()
                }
                drawPath(bolt, color = Color.White)
            }

            BrandFamily.GOOGLE_GEMINI -> Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.width * 0.34f
                val star = Path().apply {
                    moveTo(cx, cy - r)
                    quadraticTo(cx, cy, cx + r, cy)
                    quadraticTo(cx, cy, cx, cy + r)
                    quadraticTo(cx, cy, cx - r, cy)
                    quadraticTo(cx, cy, cx, cy - r)
                    close()
                }
                drawPath(star, color = Color.White)
            }

            BrandFamily.OPENAI -> Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.width * 0.25f
                val stroke = Stroke(width = this.size.width * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val hex = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r * 0.87f, cy - r * 0.5f)
                    lineTo(cx + r * 0.87f, cy + r * 0.5f)
                    lineTo(cx, cy + r)
                    lineTo(cx - r * 0.87f, cy + r * 0.5f)
                    lineTo(cx - r * 0.87f, cy - r * 0.5f)
                    close()
                }
                drawPath(hex, color = Color.White, style = stroke)
                drawCircle(color = Color.White, radius = this.size.width * 0.09f, center = Offset(cx, cy))
            }

            BrandFamily.QWEN -> Text(
                text = "Q",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.52f).sp
            )

            BrandFamily.ZHIPU_GLM -> Text(
                text = "Z",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.52f).sp
            )

            BrandFamily.META_LLAMA -> Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
                val loop = Path().apply {
                    moveTo(w * 0.24f, h * 0.54f)
                    cubicTo(w * 0.24f, h * 0.28f, w * 0.45f, h * 0.28f, w * 0.50f, h * 0.50f)
                    cubicTo(w * 0.55f, h * 0.72f, w * 0.76f, h * 0.72f, w * 0.76f, h * 0.46f)
                    cubicTo(w * 0.76f, h * 0.28f, w * 0.55f, h * 0.28f, w * 0.50f, h * 0.50f)
                    cubicTo(w * 0.45f, h * 0.72f, w * 0.24f, h * 0.72f, w * 0.24f, h * 0.54f)
                }
                drawPath(loop, color = Color.White, style = stroke)
            }

            BrandFamily.DEEPSEEK -> Text(
                text = "DS",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.38f).sp
            )

            BrandFamily.MISTRAL -> Text(
                text = "M",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.50f).sp
            )

            BrandFamily.ANTHROPIC -> Text(
                text = "A\\",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.40f).sp
            )

            BrandFamily.PARTICLE -> Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val stroke = Stroke(width = this.size.width * 0.07f)
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = this.size.width * 0.28f, center = Offset(cx, cy), style = stroke)
                drawCircle(color = Color.White, radius = this.size.width * 0.11f, center = Offset(cx, cy))
                drawCircle(color = Color(0xFFBAE6FD), radius = this.size.width * 0.07f, center = Offset(cx + this.size.width * 0.24f, cy - this.size.height * 0.16f))
            }

            BrandFamily.PRIME_INTELLECT -> Text(
                text = "PI",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.40f).sp
            )

            BrandFamily.SCALEDOWN -> Text(
                text = "SD",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = (size.value * 0.38f).sp
            )

            BrandFamily.LIQUID -> Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = this.size.width / 2f
                val w = this.size.width
                val h = this.size.height
                val drop = Path().apply {
                    moveTo(cx, h * 0.20f)
                    cubicTo(w * 0.76f, h * 0.50f, w * 0.76f, h * 0.78f, cx, h * 0.78f)
                    cubicTo(w * 0.24f, h * 0.78f, w * 0.24f, h * 0.50f, cx, h * 0.20f)
                    close()
                }
                drawPath(drop, color = Color.White)
            }

            BrandFamily.STARCODER -> Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.width * 0.30f
                val p = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r * 0.32f, cy - r * 0.32f)
                    lineTo(cx + r, cy)
                    lineTo(cx + r * 0.32f, cy + r * 0.32f)
                    lineTo(cx, cy + r)
                    lineTo(cx - r * 0.32f, cy + r * 0.32f)
                    lineTo(cx - r, cy)
                    lineTo(cx - r * 0.32f, cy - r * 0.32f)
                    close()
                }
                drawPath(p, color = Color.White)
            }

            BrandFamily.CUSTOM -> Text(
                text = "{ }",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp
            )
        }
    }
}
