package com.mrx7014.aivo.ui.screens.spaces

import com.mrx7014.aivo.domain.model.MessageRole
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

data class CapturedSpaceTurn(
    val turnKey: String,
    val role: MessageRole,
    val text: String,
    val turnIndex: Int
)

sealed interface SpaceBridgeEvent {
    data class Status(
        val supported: Boolean,
        val turnCount: Int
    ) : SpaceBridgeEvent

    data class CapturedTurn(
        val turn: CapturedSpaceTurn
    ) : SpaceBridgeEvent

    data class PageMeta(
        val url: String,
        val scrollY: Int,
        val isWakingUp: Boolean = false
    ) : SpaceBridgeEvent
}

/**
 * Pluggable transcript capture interface for Space WebView mode.
 * Implementations communicate strictly through `window.aivoSpaceBridge.postMessage(...)`
 * registered via `WebViewCompat.addWebMessageListener` (never `addJavascriptInterface`).
 */
interface SpaceTranscriptAdapter {
    val id: String
    fun matchesPage(sdk: String?, url: String): Boolean
    fun buildInjectionScript(): String
    fun parseBridgePayload(rawJson: String, json: Json): SpaceBridgeEvent?
}

/**
 * Gradio 3/4/5/6 chatbot transcript capture adapter.
 *
 * - Attaches a MutationObserver to Gradio chatbot containers (`.chatbot`, `[data-testid="chatbot"]`,
 *   `.message-wrap`, `[role="log"]`).
 * - Debounces mutations for 1300ms so streaming responses are captured ONLY after streaming settles.
 * - Deduplicates turns by index + role + content hash inside the page and again on the Kotlin side.
 * - Reports `supported: false` when no recognizable chatbot container appears after page settle.
 */
object GradioChatbotTranscriptAdapter : SpaceTranscriptAdapter {
    override val id: String = "gradio-chatbot"

    override fun matchesPage(sdk: String?, url: String): Boolean {
        val cleanSdk = sdk?.lowercase().orEmpty()
        return cleanSdk.isBlank() || cleanSdk.contains("gradio") || url.contains(".hf.space", ignoreCase = true)
    }

    override fun buildInjectionScript(): String = """
        (function() {
          if (window.__aivoGradioBridgeInstalled) return;
          if (!window.aivoSpaceBridge || typeof window.aivoSpaceBridge.postMessage !== 'function') return;
          window.__aivoGradioBridgeInstalled = true;

          var emittedKeys = Object.create(null);
          var debounceTimer = null;
          var lastTurnCount = -1;
          var reportedSupport = null;

          function post(obj) {
            try {
              window.aivoSpaceBridge.postMessage(JSON.stringify(obj));
            } catch (e) {}
          }

          function simpleHash(str) {
            var h = 2166136261;
            for (var i = 0; i < str.length; i++) {
              h ^= str.charCodeAt(i);
              h = Math.imul(h, 16777619);
            }
            return (h >>> 0).toString(16);
          }

          function findChatbotRoot() {
            var selectors = [
              '[data-testid="chatbot"]',
              '.chatbot',
              '.message-wrap',
              '[role="log"]'
            ];
            for (var i = 0; i < selectors.length; i++) {
              var el = document.querySelector(selectors[i]);
              if (el) return el;
            }
            return null;
          }

          function isStreamingActive() {
            if (document.querySelector('.pending, .generating, .progress-bar, .eta-bar, [aria-busy="true"]')) {
              return true;
            }
            return false;
          }

          function extractTurns(root) {
            var turns = [];
            var msgNodes = root.querySelectorAll(
              '[data-testid="user"], [data-testid="bot"], .message.user, .message.bot, .message-row .message, [role="listitem"]'
            );
            var seenNodes = [];
            for (var i = 0; i < msgNodes.length; i++) {
              var node = msgNodes[i];
              // Skip nested message wrappers
              var nested = false;
              for (var j = 0; j < seenNodes.length; j++) {
                if (seenNodes[j].contains(node)) { nested = true; break; }
              }
              if (nested) continue;
              seenNodes.push(node);

              var rawText = (node.innerText || node.textContent || '').trim();
              if (!rawText || rawText.length < 1) continue;

              var testId = (node.getAttribute('data-testid') || '').toLowerCase();
              var cls = (node.className || '').toString().toLowerCase();
              var parentCls = (node.parentElement && node.parentElement.className || '').toString().toLowerCase();
              var role = null;
              if (testId === 'user' || cls.indexOf('user') >= 0 || parentCls.indexOf('user-row') >= 0) {
                role = 'user';
              } else if (testId === 'bot' || cls.indexOf('bot') >= 0 || cls.indexOf('assistant') >= 0 || parentCls.indexOf('bot-row') >= 0) {
                role = 'assistant';
              }
              if (!role) continue;
              turns.push({ role: role, text: rawText.slice(0, 64000) });
            }
            return turns;
          }

          function scanAndEmit() {
            var bodyText = (document.body && document.body.innerText || '').toLowerCase();
            var waking = bodyText.indexOf('space is sleeping') >= 0 ||
                         bodyText.indexOf('waking up') >= 0 ||
                         bodyText.indexOf('preparing space') >= 0 ||
                         bodyText.indexOf('building') >= 0 && bodyText.length < 400;
            post({
              type: 'meta',
              url: window.location.href,
              scrollY: Math.round(window.scrollY || 0),
              waking: waking
            });

            var root = findChatbotRoot();
            if (!root) {
              if (reportedSupport !== false) {
                reportedSupport = false;
                post({ type: 'status', supported: false, turnCount: 0 });
              }
              return;
            }

            if (isStreamingActive()) {
              scheduleScan(1400);
              return;
            }

            var turns = extractTurns(root);
            if (reportedSupport !== true || lastTurnCount !== turns.length) {
              reportedSupport = true;
              lastTurnCount = turns.length;
              post({ type: 'status', supported: true, turnCount: turns.length });
            }

            for (var idx = 0; idx < turns.length; idx++) {
              var t = turns[idx];
              var key = idx + ':' + t.role + ':' + simpleHash(t.text);
              if (emittedKeys[key]) continue;
              emittedKeys[key] = true;
              post({
                type: 'turn',
                turnIndex: idx,
                turnKey: key,
                role: t.role,
                text: t.text
              });
            }
          }

          function scheduleScan(delayMs) {
            if (debounceTimer) clearTimeout(debounceTimer);
            debounceTimer = setTimeout(scanAndEmit, delayMs || 1300);
          }

          try {
            var observer = new MutationObserver(function() {
              scheduleScan(1300);
            });
            observer.observe(document.documentElement || document.body, {
              childList: true,
              subtree: true,
              characterData: true
            });
          } catch (e) {}

          window.addEventListener('scroll', function() {
            scheduleScan(900);
          }, { passive: true });

          // Initial check after Gradio hydrates
          setTimeout(scanAndEmit, 1800);
          setTimeout(scanAndEmit, 4500);
        })();
    """.trimIndent()

    override fun parseBridgePayload(rawJson: String, json: Json): SpaceBridgeEvent? {
        if (rawJson.length > MAX_BRIDGE_PAYLOAD_CHARS) return null
        val obj = runCatching { json.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        return when (obj["type"]?.jsonPrimitive?.contentOrNull?.lowercase()) {
            "status" -> SpaceBridgeEvent.Status(
                supported = obj["supported"]?.jsonPrimitive?.booleanOrNull == true,
                turnCount = (obj["turnCount"]?.jsonPrimitive?.intOrNull ?: 0).coerceAtLeast(0)
            )
            "meta" -> SpaceBridgeEvent.PageMeta(
                url = obj["url"]?.jsonPrimitive?.contentOrNull.orEmpty().take(2048),
                scrollY = (obj["scrollY"]?.jsonPrimitive?.intOrNull ?: 0).coerceAtLeast(0),
                isWakingUp = obj["waking"]?.jsonPrimitive?.booleanOrNull == true
            )
            "turn" -> {
                val roleStr = obj["role"]?.jsonPrimitive?.contentOrNull?.lowercase() ?: return null
                val role = when (roleStr) {
                    "user" -> MessageRole.USER
                    "assistant", "bot" -> MessageRole.ASSISTANT
                    else -> return null
                }
                val text = obj["text"]?.jsonPrimitive?.contentOrNull?.trim()?.take(MAX_TURN_CHARS)
                    ?.takeIf { it.isNotBlank() } ?: return null
                val turnIndex = (obj["turnIndex"]?.jsonPrimitive?.intOrNull ?: 0).coerceAtLeast(0)
                val turnKey = obj["turnKey"]?.jsonPrimitive?.contentOrNull?.trim()?.take(128)
                    ?.takeIf { it.isNotBlank() } ?: "$turnIndex:${role.name}:${text.hashCode()}"
                SpaceBridgeEvent.CapturedTurn(
                    CapturedSpaceTurn(
                        turnKey = turnKey,
                        role = role,
                        text = text,
                        turnIndex = turnIndex
                    )
                )
            }
            else -> null
        }
    }

    private const val MAX_BRIDGE_PAYLOAD_CHARS = 128_000
    private const val MAX_TURN_CHARS = 64_000
}

object SpaceTranscriptAdapterRegistry {
    private val adapters: List<SpaceTranscriptAdapter> = listOf(GradioChatbotTranscriptAdapter)

    fun resolve(sdk: String?, url: String): SpaceTranscriptAdapter? =
        adapters.firstOrNull { it.matchesPage(sdk, url) }
}
