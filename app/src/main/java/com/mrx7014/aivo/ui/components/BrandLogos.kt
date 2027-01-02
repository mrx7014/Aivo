package com.mrx7014.aivo.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.ui.theme.DarkwebBlood
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebCrimsonBright
import com.mrx7014.aivo.ui.theme.DarkwebSurfaceLow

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

private fun matchModelBrandOnly(modelId: String): BrandFamily? {
    val lower = modelId.trim().lowercase()
    if (lower.isEmpty()) return null
    return when {
        lower.startsWith("openrouter/") -> BrandFamily.OPENROUTER
        lower.startsWith("groq/") || lower.contains("compound") -> BrandFamily.GROQ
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
        else -> null
    }
}

private fun resolveModelBrand(modelId: String, providerPreset: ProviderPreset): BrandFamily =
    matchModelBrandOnly(modelId) ?: presetToBrand(providerPreset)

private fun presetToBrand(preset: ProviderPreset): BrandFamily = when (preset) {
    ProviderPreset.NVIDIA -> BrandFamily.NVIDIA
    ProviderPreset.OPENROUTER -> BrandFamily.OPENROUTER
    ProviderPreset.GROQ -> BrandFamily.GROQ
    ProviderPreset.GOOGLE -> BrandFamily.GEMINI
    ProviderPreset.HUGGINGFACE -> BrandFamily.HUGGINGFACE
    ProviderPreset.CUSTOM -> BrandFamily.CUSTOM
}

private fun matchProviderBrandOnly(
    providerName: String?,
    providerPreset: ProviderPreset? = null
): BrandFamily? {
    if (providerPreset != null && providerPreset != ProviderPreset.CUSTOM) {
        return presetToBrand(providerPreset)
    }
    val lower = providerName?.trim()?.lowercase().orEmpty()
    if (lower.isEmpty()) return null
    return when {
        lower.contains("openrouter") -> BrandFamily.OPENROUTER
        lower.contains("groq") -> BrandFamily.GROQ
        lower.contains("nvidia") || lower == "nim" || lower.contains("nvidia nim") -> BrandFamily.NVIDIA
        lower.contains("gemini") || lower.contains("google") -> BrandFamily.GEMINI
        lower.contains("hugging") || lower == "hf" || lower.contains("hf.space") -> BrandFamily.HUGGINGFACE
        lower.contains("openai") -> BrandFamily.OPENAI
        lower.contains("anthropic") || lower.contains("claude") -> BrandFamily.ANTHROPIC
        lower.contains("deepseek") -> BrandFamily.DEEPSEEK
        lower.contains("mistral") -> BrandFamily.MISTRAL
        lower.contains("ollama") -> BrandFamily.OLLAMA
        lower.contains("perplexity") -> BrandFamily.PERPLEXITY
        lower.contains("cohere") -> BrandFamily.COHERE
        lower.contains("xai") || lower.contains("x.ai") || lower.contains("grok") -> BrandFamily.GROK
        lower.contains("qwen") || lower.contains("dashscope") || lower.contains("alibaba") -> BrandFamily.QWEN
        lower.contains("zhipu") || lower.contains("z-ai") || lower.contains("glm") -> BrandFamily.ZHIPU_GLM
        lower.contains("kimi") || lower.contains("moonshot") -> BrandFamily.KIMI
        lower.contains("meta") -> BrandFamily.META_LLAMA
        lower.contains("microsoft") || lower.contains("azure") -> BrandFamily.MICROSOFT
        lower.contains("liquid") -> BrandFamily.LIQUID
        else -> null
    }
}

data class ChatListModelBadge(
    @DrawableRes val logoRes: Int?,
    val tintMonochrome: Boolean,
    val needsDarkLightModeBackdrop: Boolean,
    val displayName: String,
    val fallbackLetter: String?
)

/**
 * Pure, unit-testable resolver for chat header and chat list provider avatars and model display names.
 *
 * - Always resolves the logo from the **provider** (for example OpenRouter or Groq) rather than
 *   the underlying model maker.
 * - Falls back to the provider's (or model's) first letter when using a custom provider without
 *   a bundled logo.
 * - Only checks the model ID for a logo when no provider information exists at all (legacy chats).
 * - Returns an empty [ChatListModelBadge.displayName] when the model is unknown so the UI cleanly
 *   hides the model subtitle line.
 */
object ChatListModelBadgeResolver {
    fun resolve(
        modelId: String?,
        providerName: String?,
        providerPreset: ProviderPreset? = null
    ): ChatListModelBadge {
        val cleanModelId = modelId?.trim().orEmpty()
        val cleanProviderName = providerName?.trim().orEmpty()
        val displayName = if (cleanModelId.isNotEmpty()) {
            FriendlyModelName.format(cleanModelId)
        } else {
            ""
        }
        val hasProviderInfo = providerPreset != null || cleanProviderName.isNotEmpty()
        val providerBrand = matchProviderBrandOnly(cleanProviderName, providerPreset)
        val brand = when {
            providerBrand != null -> providerBrand
            !hasProviderInfo && cleanModelId.isNotEmpty() -> matchModelBrandOnly(cleanModelId)
            else -> null
        }
        val fallbackLetter = if (brand?.logoRes == null) {
            firstLetterOf(cleanProviderName)
                ?: firstLetterOf(displayName)
                ?: firstLetterOf(cleanModelId)
        } else {
            null
        }
        return ChatListModelBadge(
            logoRes = brand?.logoRes,
            tintMonochrome = brand?.tintMonochrome == true,
            needsDarkLightModeBackdrop = brand == BrandFamily.KIMI,
            displayName = displayName,
            fallbackLetter = fallbackLetter
        )
    }

    internal fun firstLetterOf(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val ch = trimmed.firstOrNull { it.isLetterOrDigit() } ?: return null
        return if (ch in 'a'..'z') ch.uppercaseChar().toString() else ch.toString()
    }
}

/**
 * Circular provider avatar for the chat list and chat header using locally bundled provider brand
 * drawables with a clean first-letter fallback for custom or legacy providers.
 */
@Composable
fun ChatListModelAvatar(
    modelId: String?,
    providerName: String?,
    providerPreset: ProviderPreset? = null,
    isUncensored: Boolean = false,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val badge = remember(modelId, providerName, providerPreset) {
        ChatListModelBadgeResolver.resolve(modelId, providerName, providerPreset)
    }
    val surfaceColor = if (isUncensored) {
        DarkwebSurfaceLow
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val isDarkSurface = isUncensored || surfaceColor.luminance() < 0.35f
    val monoTint = if (isDarkSurface) Color(0xFFF3F6F8) else Color(0xFF15191E)

    val containerBg = when {
        badge.logoRes != null && badge.needsDarkLightModeBackdrop && !isDarkSurface -> Color(0xFF181C22)
        badge.logoRes != null -> surfaceColor
        badge.fallbackLetter != null && isUncensored -> DarkwebBlood
        badge.fallbackLetter != null -> MaterialTheme.colorScheme.primaryContainer
        else -> surfaceColor
    }
    val borderColor = if (isUncensored) {
        DarkwebBorder
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerBg)
            .border(width = 0.8.dp, color = borderColor, shape = CircleShape)
    ) {
        when {
            badge.logoRes != null -> {
                Image(
                    painter = painterResource(badge.logoRes),
                    contentDescription = providerName?.takeIf { it.isNotBlank() } ?: badge.displayName.ifBlank { null },
                    contentScale = ContentScale.Fit,
                    colorFilter = if (badge.tintMonochrome) ColorFilter.tint(monoTint) else null,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding((size.value * 0.20f).dp)
                )
            }
            badge.fallbackLetter != null -> {
                Text(
                    text = badge.fallbackLetter,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = if (isUncensored) DarkwebCrimsonBright else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size((size.value * 0.48f).dp)
                )
            }
        }
    }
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
