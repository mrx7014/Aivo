package com.mrx7014.aivo.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.domain.model.ProviderPreset

private enum class BrandFamily(
    @DrawableRes val logoRes: Int?,
    val tintMonochrome: Boolean = false
) {
    NVIDIA(R.drawable.ic_brand_nvidia),
    OPENROUTER(R.drawable.ic_brand_openrouter, tintMonochrome = true),
    GROQ(R.drawable.ic_brand_groq),
    GOOGLE(R.drawable.ic_brand_google),
    GEMINI(R.drawable.ic_brand_gemini),
    GEMMA(R.drawable.ic_brand_gemma),
    HUGGINGFACE(R.drawable.ic_brand_huggingface),
    OPENAI(R.drawable.ic_brand_openai, tintMonochrome = true),
    QWEN(R.drawable.ic_brand_qwen),
    ZHIPU_GLM(R.drawable.ic_brand_zhipu),
    META_LLAMA(R.drawable.ic_brand_meta),
    DEEPSEEK(R.drawable.ic_brand_deepseek),
    MISTRAL(R.drawable.ic_brand_mistral),
    ANTHROPIC(R.drawable.ic_brand_anthropic),
    GROK(R.drawable.ic_brand_grok, tintMonochrome = true),
    COHERE(R.drawable.ic_brand_cohere),
    PERPLEXITY(R.drawable.ic_brand_perplexity),
    MICROSOFT(R.drawable.ic_brand_microsoft),
    KIMI(R.drawable.ic_brand_kimi),
    LIQUID(R.drawable.ic_brand_liquid, tintMonochrome = true),
    OLLAMA(R.drawable.ic_brand_ollama, tintMonochrome = true),
    CUSTOM(null)
}

private fun resolveModelBrand(modelId: String, providerPreset: ProviderPreset): BrandFamily {
    val lower = modelId.lowercase()
    return when {
        lower.startsWith("openrouter/") -> BrandFamily.OPENROUTER
        lower.contains("nvidia") || lower.contains("nemotron") -> BrandFamily.NVIDIA
        lower.contains("gemma") -> BrandFamily.GEMMA
        lower.contains("gemini") -> BrandFamily.GEMINI
        lower.contains("google") -> BrandFamily.GOOGLE
        lower.contains("openai") || lower.contains("gpt") || lower.startsWith("o1") || lower.startsWith("o3") || lower.startsWith("o4") -> BrandFamily.OPENAI
        lower.contains("qwen") -> BrandFamily.QWEN
        lower.contains("z-ai") || lower.contains("glm") || lower.contains("zhipu") -> BrandFamily.ZHIPU_GLM
        lower.contains("llama") || lower.contains("meta") -> BrandFamily.META_LLAMA
        lower.contains("deepseek") -> BrandFamily.DEEPSEEK
        lower.contains("mistral") || lower.contains("mixtral") || lower.contains("codestral") || lower.contains("pixtral") -> BrandFamily.MISTRAL
        lower.contains("anthropic") || lower.contains("claude") -> BrandFamily.ANTHROPIC
        lower.contains("grok") || lower.contains("x-ai") || lower.contains("xai/") -> BrandFamily.GROK
        lower.contains("cohere") || lower.contains("command-") -> BrandFamily.COHERE
        lower.contains("perplexity") || lower.contains("sonar") -> BrandFamily.PERPLEXITY
        lower.contains("microsoft") || lower.contains("phi-") || lower.contains("wizardlm") -> BrandFamily.MICROSOFT
        lower.contains("kimi") || lower.contains("moonshot") -> BrandFamily.KIMI
        lower.contains("liquid") || lower.contains("lfm") -> BrandFamily.LIQUID
        lower.contains("ollama") -> BrandFamily.OLLAMA
        lower.contains("huggingface") || lower.contains("bigcode") || lower.contains("starcoder") || lower.contains("hf.space") -> BrandFamily.HUGGINGFACE
        else -> presetToBrand(providerPreset)
    }
}

private fun presetToBrand(preset: ProviderPreset): BrandFamily = when (preset) {
    ProviderPreset.NVIDIA -> BrandFamily.NVIDIA
    ProviderPreset.OPENROUTER -> BrandFamily.OPENROUTER
    ProviderPreset.GROQ -> BrandFamily.GROQ
    ProviderPreset.GOOGLE -> BrandFamily.GEMINI
    ProviderPreset.HUGGINGFACE -> BrandFamily.HUGGINGFACE
    ProviderPreset.CUSTOM -> BrandFamily.CUSTOM
}

/**
 * Official brand logo badge for an AI provider (NVIDIA, OpenRouter, Groq, Google Gemini, Hugging Face, Custom).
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
        showContainer = size >= 24.dp,
        modifier = modifier
    )
}

/**
 * Official brand logo badge for any model card based on its model family and provider preset.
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
        showContainer = true,
        modifier = modifier
    )
}

@Composable
private fun BrandEmblem(
    brand: BrandFamily,
    size: Dp,
    showContainer: Boolean,
    modifier: Modifier = Modifier
) {
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val isDarkSurface = surfaceColor.luminance() < 0.35f
    val monoTint = if (isDarkSurface) Color(0xFFF3F6F8) else Color(0xFF15191E)

    val corner = (size.value * 0.28f).dp
    val shape = RoundedCornerShape(corner)
    val boxModifier = if (showContainer) {
        modifier
            .size(size)
            .clip(shape)
            .background(
                if (brand == BrandFamily.KIMI && !isDarkSurface) {
                    Color(0xFF181C22)
                } else {
                    surfaceColor
                }
            )
            .border(
                width = 0.8.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                shape = shape
            )
            .padding((size.value * 0.16f).dp)
    } else {
        modifier.size(size)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = boxModifier
    ) {
        val drawableRes = brand.logoRes
        if (drawableRes != null) {
            Image(
                painter = painterResource(drawableRes),
                contentDescription = brand.name,
                contentScale = ContentScale.Fit,
                colorFilter = if (brand.tintMonochrome) ColorFilter.tint(monoTint) else null,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Hub,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
