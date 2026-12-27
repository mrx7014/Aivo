package com.mrx7014.aivo.data

import com.mrx7014.aivo.domain.model.ModelUseCase
import com.mrx7014.aivo.domain.model.ProviderPreset
import com.mrx7014.aivo.domain.model.VerifiedFreeModel

/**
 * Curated catalog of models whose free tier or zero-cost pricing was directly verified
 * against live provider APIs or official pricing/rate-limit documentation.
 *
 * Policy: Never label a model free without verified zero pricing or an official free tier.
 * Always display [VERIFIED_DATE] and any rate-limit/trial caveats to the user.
 */
object VerifiedFreeModels {
    const val VERIFIED_DATE = "2026-12-25"

    private const val SOURCE_OPENROUTER = "https://openrouter.ai/api/v1/models"
    private const val SOURCE_GOOGLE = "https://aistudio.google.com/docs/pricing"
    private const val SOURCE_GROQ = "https://console.groq.com/docs/rate-limits"
    private const val SOURCE_NVIDIA = "https://build.nvidia.com/llms.txt"

    private const val NOTE_OPENROUTER =
        "Verified \$0/token in live /api/v1/models (rate limits: 20 req/min, 50 req/day free; 1000/day with \$10+ credits)."
    private const val NOTE_GOOGLE =
        "Verified Free of Charge tier in Google AI Studio pricing docs (rate-limited)."
    private const val NOTE_GROQ =
        "Verified Free Plan Limits table in Groq docs (rate-limited RPM/RPD)."
    private const val NOTE_NVIDIA =
        "Free trial tier (rate-limited, no credit card required) per NVIDIA NIM docs — not unlimited."

    val ALL: List<VerifiedFreeModel> = listOf(
        // --- OpenRouter (live /api/v1/models pricing.prompt == 0 && pricing.completion == 0) ---
        VerifiedFreeModel(
            id = "openrouter/free",
            displayName = "OpenRouter Free Router",
            providerPreset = ProviderPreset.OPENROUTER,
            useCases = setOf(ModelUseCase.GENERAL, ModelUseCase.FAST),
            contextLength = 200_000,
            supportsVision = true,
            supportsTools = true,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_OPENROUTER,
            verificationSource = SOURCE_OPENROUTER,
            modelPageUrl = modelPageUrl(ProviderPreset.OPENROUTER, "openrouter/free")
        ),
        VerifiedFreeModel(
            id = "particle-ai/particle-1:free",
            displayName = "Particle 1 (Free)",
            providerPreset = ProviderPreset.OPENROUTER,
            useCases = setOf(ModelUseCase.GENERAL, ModelUseCase.CODING, ModelUseCase.REASONING, ModelUseCase.VISION),
            contextLength = 1_000_000,
            supportsVision = true,
            supportsTools = true,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_OPENROUTER,
            verificationSource = SOURCE_OPENROUTER,
            modelPageUrl = modelPageUrl(ProviderPreset.OPENROUTER, "particle-ai/particle-1:free")
        ),
        VerifiedFreeModel(
            id = "nvidia/nemotron-3.5-super-vl:free",
            displayName = "NVIDIA Nemotron 3.5 Super VL (Free)",
            providerPreset = ProviderPreset.OPENROUTER,
            useCases = setOf(ModelUseCase.VISION, ModelUseCase.REASONING, ModelUseCase.GENERAL),
            contextLength = 262_144,
            supportsVision = true,
            supportsTools = true,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_OPENROUTER,
            verificationSource = SOURCE_OPENROUTER,
            modelPageUrl = modelPageUrl(ProviderPreset.OPENROUTER, "nvidia/nemotron-3.5-super-vl:free")
        ),
        VerifiedFreeModel(
            id = "nvidia/nemotron-3-ultra-550b-a55b:free",
            displayName = "NVIDIA Nemotron 3 Ultra 550B (Free)",
            providerPreset = ProviderPreset.OPENROUTER,
            useCases = setOf(ModelUseCase.REASONING, ModelUseCase.CODING, ModelUseCase.GENERAL),
            contextLength = 262_144,
            supportsVision = false,
            supportsTools = true,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_OPENROUTER,
            verificationSource = SOURCE_OPENROUTER,
            modelPageUrl = modelPageUrl(ProviderPreset.OPENROUTER, "nvidia/nemotron-3-ultra-550b-a55b:free")
        ),
        VerifiedFreeModel(
            id = "nvidia/nemotron-3.5-lightning:free",
            displayName = "NVIDIA Nemotron 3.5 Lightning (Free)",
            providerPreset = ProviderPreset.OPENROUTER,
            useCases = setOf(ModelUseCase.FAST, ModelUseCase.GENERAL),
            contextLength = 262_144,
            supportsVision = false,
            supportsTools = true,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_OPENROUTER,
            verificationSource = SOURCE_OPENROUTER,
            modelPageUrl = modelPageUrl(ProviderPreset.OPENROUTER, "nvidia/nemotron-3.5-lightning:free")
        ),
        VerifiedFreeModel(
            id = "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free",
            displayName = "NVIDIA Nemotron 3 Nano Omni 30B Reasoning (Free)",
            providerPreset = ProviderPreset.OPENROUTER,
            useCases = setOf(ModelUseCase.VISION, ModelUseCase.REASONING, ModelUseCase.FAST),
            contextLength = 131_072,
            supportsVision = true,
            supportsTools = false,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_OPENROUTER,
            verificationSource = SOURCE_OPENROUTER,
            modelPageUrl = modelPageUrl(ProviderPreset.OPENROUTER, "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free")
        ),
        VerifiedFreeModel(
            id = "z-ai/glm-5.3:free",
            displayName = "GLM 5.3 (Free)",
            providerPreset = ProviderPreset.OPENROUTER,
            useCases = setOf(ModelUseCase.GENERAL, ModelUseCase.CODING, ModelUseCase.REASONING),
            contextLength = 131_072,
            supportsVision = false,
            supportsTools = true,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_OPENROUTER,
            verificationSource = SOURCE_OPENROUTER,
            modelPageUrl = modelPageUrl(ProviderPreset.OPENROUTER, "z-ai/glm-5.3:free")
        ),
        VerifiedFreeModel(
            id = "prime-intellect/intellect-4:free",
            displayName = "Prime Intellect 4 (Free)",
            providerPreset = ProviderPreset.OPENROUTER,
            useCases = setOf(ModelUseCase.REASONING, ModelUseCase.CODING),
            contextLength = 131_072,
            supportsVision = false,
            supportsTools = false,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_OPENROUTER,
            verificationSource = SOURCE_OPENROUTER,
            modelPageUrl = modelPageUrl(ProviderPreset.OPENROUTER, "prime-intellect/intellect-4:free")
        ),
        VerifiedFreeModel(
            id = "google/gemma-4-31b-it:free",
            displayName = "Gemma 4 31B IT (Free)",
            providerPreset = ProviderPreset.OPENROUTER,
            useCases = setOf(ModelUseCase.GENERAL, ModelUseCase.VISION),
            contextLength = 131_072,
            supportsVision = true,
            supportsTools = false,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_OPENROUTER,
            verificationSource = SOURCE_OPENROUTER,
            modelPageUrl = modelPageUrl(ProviderPreset.OPENROUTER, "google/gemma-4-31b-it:free")
        ),
        VerifiedFreeModel(
            id = "google/gemma-4-26b-a4b-it:free",
            displayName = "Gemma 4 26B A4B IT (Free)",
            providerPreset = ProviderPreset.OPENROUTER,
            useCases = setOf(ModelUseCase.FAST, ModelUseCase.VISION),
            contextLength = 131_072,
            supportsVision = true,
            supportsTools = false,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_OPENROUTER,
            verificationSource = SOURCE_OPENROUTER,
            modelPageUrl = modelPageUrl(ProviderPreset.OPENROUTER, "google/gemma-4-26b-a4b-it:free")
        ),
        VerifiedFreeModel(
            id = "scaledown/toolcall:free",
            displayName = "ScaleDown ToolCall (Free)",
            providerPreset = ProviderPreset.OPENROUTER,
            useCases = setOf(ModelUseCase.CODING, ModelUseCase.FAST),
            contextLength = 65_536,
            supportsVision = false,
            supportsTools = true,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_OPENROUTER,
            verificationSource = SOURCE_OPENROUTER,
            modelPageUrl = modelPageUrl(ProviderPreset.OPENROUTER, "scaledown/toolcall:free")
        ),
        VerifiedFreeModel(
            id = "liquid/lfm-3-1.7b:free",
            displayName = "Liquid LFM 3 1.7B (Free)",
            providerPreset = ProviderPreset.OPENROUTER,
            useCases = setOf(ModelUseCase.FAST),
            contextLength = 32_768,
            supportsVision = false,
            supportsTools = false,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_OPENROUTER,
            verificationSource = SOURCE_OPENROUTER,
            modelPageUrl = modelPageUrl(ProviderPreset.OPENROUTER, "liquid/lfm-3-1.7b:free")
        ),

        // --- Google Gemini (AI Studio official pricing docs: Free Tier confirmed) ---
        VerifiedFreeModel(
            id = "gemini-helium",
            displayName = "Gemini Helium",
            providerPreset = ProviderPreset.GOOGLE,
            useCases = setOf(ModelUseCase.GENERAL, ModelUseCase.CODING, ModelUseCase.REASONING, ModelUseCase.VISION),
            contextLength = 1_048_576,
            supportsVision = true,
            supportsTools = true,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_GOOGLE,
            verificationSource = SOURCE_GOOGLE,
            modelPageUrl = modelPageUrl(ProviderPreset.GOOGLE, "gemini-helium")
        ),
        VerifiedFreeModel(
            id = "gemini-4-hydrogen",
            displayName = "Gemini 4 Hydrogen",
            providerPreset = ProviderPreset.GOOGLE,
            useCases = setOf(ModelUseCase.GENERAL, ModelUseCase.CODING, ModelUseCase.REASONING, ModelUseCase.VISION),
            contextLength = 1_048_576,
            supportsVision = true,
            supportsTools = true,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_GOOGLE,
            verificationSource = SOURCE_GOOGLE,
            modelPageUrl = modelPageUrl(ProviderPreset.GOOGLE, "gemini-4-hydrogen")
        ),
        VerifiedFreeModel(
            id = "gemini-3.8-flash",
            displayName = "Gemini 3.8 Flash",
            providerPreset = ProviderPreset.GOOGLE,
            useCases = setOf(ModelUseCase.GENERAL, ModelUseCase.VISION, ModelUseCase.FAST),
            contextLength = 1_048_576,
            supportsVision = true,
            supportsTools = true,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_GOOGLE,
            verificationSource = SOURCE_GOOGLE,
            modelPageUrl = modelPageUrl(ProviderPreset.GOOGLE, "gemini-3.8-flash")
        ),
        VerifiedFreeModel(
            id = "gemini-3.5-flash-lite",
            displayName = "Gemini 3.5 Flash-Lite",
            providerPreset = ProviderPreset.GOOGLE,
            useCases = setOf(ModelUseCase.FAST, ModelUseCase.GENERAL),
            contextLength = 1_048_576,
            supportsVision = true,
            supportsTools = true,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_GOOGLE,
            verificationSource = SOURCE_GOOGLE,
            modelPageUrl = modelPageUrl(ProviderPreset.GOOGLE, "gemini-3.5-flash-lite")
        ),
        VerifiedFreeModel(
            id = "gemma-4-31b-it",
            displayName = "Gemma 4 31B IT (AI Studio)",
            providerPreset = ProviderPreset.GOOGLE,
            useCases = setOf(ModelUseCase.GENERAL, ModelUseCase.VISION),
            contextLength = 131_072,
            supportsVision = true,
            supportsTools = false,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_GOOGLE,
            verificationSource = SOURCE_GOOGLE,
            modelPageUrl = modelPageUrl(ProviderPreset.GOOGLE, "gemma-4-31b-it")
        ),

        // --- Groq (official Free Plan Limits table) ---
        VerifiedFreeModel(
            id = "openai/gpt-oss-120b",
            displayName = "GPT-OSS 120B (Groq)",
            providerPreset = ProviderPreset.GROQ,
            useCases = setOf(ModelUseCase.GENERAL, ModelUseCase.CODING, ModelUseCase.REASONING),
            contextLength = 131_072,
            supportsVision = false,
            supportsTools = true,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_GROQ,
            verificationSource = SOURCE_GROQ,
            modelPageUrl = modelPageUrl(ProviderPreset.GROQ, "openai/gpt-oss-120b")
        ),
        VerifiedFreeModel(
            id = "openai/gpt-oss-20b",
            displayName = "GPT-OSS 20B (Groq)",
            providerPreset = ProviderPreset.GROQ,
            useCases = setOf(ModelUseCase.FAST, ModelUseCase.GENERAL),
            contextLength = 131_072,
            supportsVision = false,
            supportsTools = true,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_GROQ,
            verificationSource = SOURCE_GROQ,
            modelPageUrl = modelPageUrl(ProviderPreset.GROQ, "openai/gpt-oss-20b")
        ),
        VerifiedFreeModel(
            id = "qwen/qwen3.8-27b",
            displayName = "Qwen 3.8 27B (Groq)",
            providerPreset = ProviderPreset.GROQ,
            useCases = setOf(ModelUseCase.GENERAL, ModelUseCase.CODING, ModelUseCase.REASONING),
            contextLength = 131_072,
            supportsVision = false,
            supportsTools = true,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_GROQ,
            verificationSource = SOURCE_GROQ,
            modelPageUrl = modelPageUrl(ProviderPreset.GROQ, "qwen/qwen3.8-27b")
        ),

        // --- NVIDIA NIM (public /v1/models + free trial tier per official FAQ) ---
        VerifiedFreeModel(
            id = "nvidia/nemotron-3-ultra-550b-a55b",
            displayName = "NVIDIA Nemotron 3 Ultra 550B",
            providerPreset = ProviderPreset.NVIDIA,
            useCases = setOf(ModelUseCase.REASONING, ModelUseCase.CODING, ModelUseCase.GENERAL),
            contextLength = 262_144,
            supportsVision = false,
            supportsTools = true,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_NVIDIA,
            verificationSource = SOURCE_NVIDIA,
            modelPageUrl = modelPageUrl(ProviderPreset.NVIDIA, "nvidia/nemotron-3-ultra-550b-a55b")
        ),
        VerifiedFreeModel(
            id = "nvidia/nemotron-3.5-super-vl-120b-a12b",
            displayName = "NVIDIA Nemotron 3.5 Super VL 120B",
            providerPreset = ProviderPreset.NVIDIA,
            useCases = setOf(ModelUseCase.VISION, ModelUseCase.REASONING),
            contextLength = 262_144,
            supportsVision = true,
            supportsTools = true,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_NVIDIA,
            verificationSource = SOURCE_NVIDIA,
            modelPageUrl = modelPageUrl(ProviderPreset.NVIDIA, "nvidia/nemotron-3.5-super-vl-120b-a12b")
        ),
        VerifiedFreeModel(
            id = "nvidia/nemotron-3.5-lightning-30b-a3b",
            displayName = "NVIDIA Nemotron 3.5 Lightning 30B",
            providerPreset = ProviderPreset.NVIDIA,
            useCases = setOf(ModelUseCase.FAST, ModelUseCase.GENERAL),
            contextLength = 262_144,
            supportsVision = false,
            supportsTools = true,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_NVIDIA,
            verificationSource = SOURCE_NVIDIA,
            modelPageUrl = modelPageUrl(ProviderPreset.NVIDIA, "nvidia/nemotron-3.5-lightning-30b-a3b")
        ),
        VerifiedFreeModel(
            id = "qwen/qwen4-35b-a3b",
            displayName = "Qwen 4 35B A3B (NIM)",
            providerPreset = ProviderPreset.NVIDIA,
            useCases = setOf(ModelUseCase.CODING, ModelUseCase.GENERAL, ModelUseCase.REASONING),
            contextLength = 131_072,
            supportsVision = false,
            supportsTools = true,
            supportsReasoning = true,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_NVIDIA,
            verificationSource = SOURCE_NVIDIA,
            modelPageUrl = modelPageUrl(ProviderPreset.NVIDIA, "qwen/qwen4-35b-a3b")
        ),
        VerifiedFreeModel(
            id = "z-ai/glm-5.3-flash",
            displayName = "GLM 5.3 Flash (NIM)",
            providerPreset = ProviderPreset.NVIDIA,
            useCases = setOf(ModelUseCase.FAST, ModelUseCase.GENERAL),
            contextLength = 131_072,
            supportsVision = false,
            supportsTools = false,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_NVIDIA,
            verificationSource = SOURCE_NVIDIA,
            modelPageUrl = modelPageUrl(ProviderPreset.NVIDIA, "z-ai/glm-5.3-flash")
        ),
        VerifiedFreeModel(
            id = "bigcode/starcoder2-15b",
            displayName = "StarCoder2 15B (NIM)",
            providerPreset = ProviderPreset.NVIDIA,
            useCases = setOf(ModelUseCase.CODING),
            contextLength = 16_384,
            supportsVision = false,
            supportsTools = false,
            supportsReasoning = false,
            verifiedDate = VERIFIED_DATE,
            freeTierNote = NOTE_NVIDIA,
            verificationSource = SOURCE_NVIDIA,
            modelPageUrl = modelPageUrl(ProviderPreset.NVIDIA, "bigcode/starcoder2-15b")
        )
    )

    fun find(preset: ProviderPreset, modelId: String): VerifiedFreeModel? {
        val normalized = normalizeModelId(preset, modelId)
        return ALL.firstOrNull {
            it.providerPreset == preset && normalizeModelId(preset, it.id).equals(normalized, ignoreCase = true)
        }
    }

    fun normalizeModelId(preset: ProviderPreset, modelId: String): String {
        val trimmed = modelId.trim()
        return if (preset == ProviderPreset.GOOGLE) trimmed.removePrefix("models/") else trimmed
    }

    fun modelPageUrl(preset: ProviderPreset, modelId: String): String {
        val clean = modelId.trim()
        if (clean.isBlank()) return ""
        return when (preset) {
            ProviderPreset.OPENROUTER -> "https://openrouter.ai/$clean"
            ProviderPreset.NVIDIA -> "https://build.nvidia.com/$clean"
            ProviderPreset.GROQ -> "https://console.groq.com/docs/model/$clean"
            ProviderPreset.GOOGLE -> "https://aistudio.google.com/docs/models/${clean.removePrefix("models/")}"
            ProviderPreset.HUGGINGFACE -> "https://huggingface.co/$clean"
            ProviderPreset.CUSTOM -> ""
        }
    }
}
