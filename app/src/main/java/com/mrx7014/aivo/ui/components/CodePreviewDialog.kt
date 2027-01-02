package com.mrx7014.aivo.ui.components

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mrx7014.aivo.R
import java.io.ByteArrayInputStream

/**
 * Checks whether a fenced code block can be previewed in the sandboxed WebView.
 */
fun isPreviewableCodeBlock(language: String, code: String): Boolean {
    val lang = language.trim().lowercase()
    if (lang in setOf("html", "htm", "svg", "mermaid", "mmd")) return true
    val trimmed = code.trimStart().lowercase()
    return trimmed.startsWith("<!doctype html") ||
        trimmed.startsWith("<html") ||
        trimmed.startsWith("<svg")
}

/**
 * Detects standalone raw HTML or SVG markup in an assistant reply (outside fenced code blocks)
 * so the user can launch the isolated preview directly from the reply action bar.
 */
fun extractStandalonePreviewableReply(content: String): Pair<String, String>? {
    val trimmed = content.trim()
    if (trimmed.length < 16) return null
    // If fenced code blocks already exist, each block already offers its own Preview button.
    if (trimmed.contains("```")) return null
    val lower = trimmed.lowercase()
    if (lower.startsWith("<!doctype html") || lower.startsWith("<html")) {
        return "html" to trimmed
    }
    val svgStart = lower.indexOf("<svg")
    val svgEnd = lower.lastIndexOf("</svg>")
    if (svgStart >= 0 && svgEnd > svgStart) {
        return "svg" to trimmed.substring(svgStart, svgEnd + 6)
    }
    return null
}

/**
 * Strictly sandboxed live preview dialog for HTML, CSS, SVG, and Mermaid code blocks.
 * - Zero `addJavascriptInterface`.
 * - File access, content access, geolocation, DOM storage, network images, and network loads are disabled.
 * - Strict offline Content-Security-Policy injected into every document (`default-src 'none'`).
 * - All external HTTP/HTTPS/file/content requests and navigations are intercepted and blocked.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CodePreviewDialog(
    language: String,
    code: String,
    onDismiss: () -> Unit
) {
    var darkCanvas by remember { mutableStateOf(true) }
    val htmlDocument = remember(language, code, darkCanvas) {
        buildSandboxedHtml(language = language, code = code, darkMode = darkCanvas)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.code_preview_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${stringResource(R.string.code_preview_subtitle, language.ifBlank { "HTML" }.uppercase())} · ${stringResource(R.string.code_preview_sandbox_badge)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { darkCanvas = !darkCanvas }) {
                            Icon(
                                imageVector = if (darkCanvas) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = stringResource(R.string.code_preview_toggle_theme)
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close)
                            )
                        }
                    }
                }

                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    factory = { context ->
                        WebView(context).apply {
                            settings.apply {
                                javaScriptEnabled = true
                                allowFileAccess = false
                                allowContentAccess = false
                                @Suppress("DEPRECATION")
                                allowFileAccessFromFileURLs = false
                                @Suppress("DEPRECATION")
                                allowUniversalAccessFromFileURLs = false
                                domStorageEnabled = false
                                @Suppress("DEPRECATION")
                                databaseEnabled = false
                                setGeolocationEnabled(false)
                                builtInZoomControls = true
                                displayZoomControls = false
                                loadWithOverviewMode = true
                                useWideViewPort = true
                                cacheMode = WebSettings.LOAD_NO_CACHE
                                blockNetworkLoads = true
                                blockNetworkImage = true
                                loadsImagesAutomatically = false
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean = true

                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): WebResourceResponse? {
                                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                    if (scheme != "about" && scheme != "data") {
                                        return WebResourceResponse(
                                            "text/plain",
                                            "utf-8",
                                            204,
                                            "Blocked by Aivo Sandbox",
                                            emptyMap(),
                                            ByteArrayInputStream(ByteArray(0))
                                        )
                                    }
                                    return super.shouldInterceptRequest(view, request)
                                }
                            }
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL(
                            "about:blank",
                            htmlDocument,
                            "text/html",
                            "utf-8",
                            null
                        )
                    },
                    onRelease = { webView ->
                        runCatching {
                            webView.stopLoading()
                            webView.loadUrl("about:blank")
                            webView.clearHistory()
                            webView.removeAllViews()
                            webView.destroy()
                        }
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

private const val SANDBOX_CSP_META =
    """<meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; img-src data:; font-src data:; connect-src 'none'; frame-src 'none'; object-src 'none'; base-uri 'none'; form-action 'none';"/>"""

internal fun injectOfflineCsp(html: String): String {
    val headMatch = Regex("""<head[^>]*>""", RegexOption.IGNORE_CASE).find(html)
    if (headMatch != null) {
        val insertPos = headMatch.range.last + 1
        return html.substring(0, insertPos) + "\n$SANDBOX_CSP_META\n" + html.substring(insertPos)
    }
    val htmlMatch = Regex("""<html[^>]*>""", RegexOption.IGNORE_CASE).find(html)
    if (htmlMatch != null) {
        val insertPos = htmlMatch.range.last + 1
        return html.substring(0, insertPos) + "\n<head>$SANDBOX_CSP_META</head>\n" + html.substring(insertPos)
    }
    return "$SANDBOX_CSP_META\n$html"
}

internal fun buildSandboxedHtml(language: String, code: String, darkMode: Boolean): String {
    val bg = if (darkMode) "#101418" else "#FAFAFC"
    val fg = if (darkMode) "#ECEEF2" else "#151921"
    val card = if (darkMode) "#1C232B" else "#FFFFFF"
    val border = if (darkMode) "#334155" else "#CBD5E1"
    val accent = if (darkMode) "#38BDF8" else "#0284C7"
    val lang = language.trim().lowercase()

    if (lang == "mermaid" || lang == "mmd") {
        val escapedMermaid = code
            .replace("\\", "\\\\")
            .replace("`", "\\`")
            .replace("$", "\\$")
        return """
            <!doctype html>
            <html>
            <head>
              <meta charset="utf-8"/>
              $SANDBOX_CSP_META
              <meta name="viewport" content="width=device-width,initial-scale=1"/>
              <style>
                * { box-sizing: border-box; }
                body { margin: 0; padding: 16px; background: $bg; color: $fg; font-family: system-ui, -apple-system, sans-serif; }
                #stage { display: flex; justify-content: center; align-items: flex-start; min-height: 75vh; overflow: auto; }
                svg { max-width: 100%; height: auto; }
                pre { background: $card; border: 1px solid $border; padding: 12px; border-radius: 12px; overflow: auto; font-size: 13px; }
              </style>
            </head>
            <body>
              <div id="stage"></div>
              <script>
                (function() {
                  const src = `$escapedMermaid`.trim();
                  const stage = document.getElementById('stage');
                  const lines = src.split(/\r?\n/).map(l => l.trim()).filter(l => l && !l.startsWith('%%'));
                  const esc = s => String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');

                  if (!lines.length) {
                    stage.innerHTML = '<pre>Empty Mermaid diagram</pre>';
                    return;
                  }

                  const header = lines[0].toLowerCase();
                  if (header.startsWith('sequencediagram')) {
                    const participants = [];
                    const addPart = p => { if (p && !participants.includes(p)) participants.push(p); };
                    const msgs = [];
                    for (let i = 1; i < lines.length; i++) {
                      const l = lines[i];
                      const pm = l.match(/^participant\s+([^\s]+)(?:\s+as\s+(.+))?$/i);
                      if (pm) { addPart(pm[1]); continue; }
                      const mm = l.match(/^([^-\s]+)\s*(--?>>?|--?>|->)\s*([^:\s]+)\s*:\s*(.*)$/);
                      if (mm) {
                        addPart(mm[1]); addPart(mm[3]);
                        msgs.push({ from: mm[1], arrow: mm[2], to: mm[3], text: mm[4] });
                      }
                    }
                    const colW = 160, padX = 50, topY = 56, stepY = 58;
                    const w = Math.max(360, participants.length * colW + padX);
                    const h = topY + (msgs.length + 1) * stepY + 40;
                    const px = name => padX + participants.indexOf(name) * colW + 55;
                    let svg = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ' + w + ' ' + h + '" width="' + w + '" height="' + h + '">';
                    svg += '<defs><marker id="arr" markerWidth="10" markerHeight="7" refX="9" refY="3.5" orient="auto"><polygon points="0 0, 10 3.5, 0 7" fill="$accent"/></marker></defs>';
                    participants.forEach(p => {
                      const x = px(p);
                      svg += '<line x1="' + x + '" y1="48" x2="' + x + '" y2="' + (h - 24) + '" stroke="$border" stroke-dasharray="5,5" stroke-width="1.5"/>';
                      svg += '<rect x="' + (x - 56) + '" y="14" width="112" height="34" rx="10" fill="$card" stroke="$accent" stroke-width="1.6"/>';
                      svg += '<text x="' + x + '" y="36" text-anchor="middle" fill="$fg" font-size="13" font-weight="600">' + esc(p) + '</text>';
                    });
                    msgs.forEach((m, idx) => {
                      const y = topY + (idx + 1) * stepY;
                      const x1 = px(m.from), x2 = px(m.to);
                      const dash = m.arrow.startsWith('--') ? ' stroke-dasharray="6,4"' : '';
                      svg += '<line x1="' + x1 + '" y1="' + y + '" x2="' + x2 + '" y2="' + y + '" stroke="$accent" stroke-width="2"' + dash + ' marker-end="url(#arr)"/>';
                      svg += '<text x="' + ((x1 + x2) / 2) + '" y="' + (y - 8) + '" text-anchor="middle" fill="$fg" font-size="12">' + esc(m.text) + '</text>';
                    });
                    svg += '</svg>';
                    stage.innerHTML = svg;
                    return;
                  }

                  // Flowchart / graph parser (TD, TB, LR, RL)
                  const isLR = /\b(LR|RL)\b/i.test(lines[0]);
                  const nodes = new Map();
                  const edges = [];
                  const ensureNode = (raw) => {
                    const m = raw.trim().match(/^([A-Za-z0-9_]+)(?:\s*(?:\[([^\]]+)\]|\(([^)]+)\)|\{([^}]+)\}))?/);
                    if (!m) return null;
                    const id = m[1];
                    const label = (m[2] || m[3] || m[4] || id).replace(/^["']|["']$/g, '').trim();
                    const shape = m[4] ? 'diamond' : (m[3] ? 'round' : 'rect');
                    if (!nodes.has(id)) nodes.set(id, { id, label, shape, level: 0 });
                    else if (m[2] || m[3] || m[4]) { nodes.get(id).label = label; nodes.get(id).shape = shape; }
                    return id;
                  };
                  for (let i = 1; i < lines.length; i++) {
                    const l = lines[i];
                    if (/^(subgraph|end|style|classDef|class|linkStyle)\b/i.test(l)) continue;
                    const em = l.match(/^(.+?)\s*(?:-->|-.->|==>|--\s*([^->]+?)\s*-->|-->\|([^|]+)\|)\s*(.+)$/);
                    if (em) {
                      const a = ensureNode(em[1]);
                      const b = ensureNode(em[4]);
                      const lbl = (em[2] || em[3] || '').trim();
                      if (a && b) edges.push({ from: a, to: b, label: lbl });
                    } else {
                      ensureNode(l);
                    }
                  }
                  if (nodes.size === 0) {
                    stage.innerHTML = '<pre>' + esc(src) + '</pre>';
                    return;
                  }
                  for (let pass = 0; pass < nodes.size; pass++) {
                    edges.forEach(e => {
                      const nf = nodes.get(e.from), nt = nodes.get(e.to);
                      if (nf && nt && nt.level <= nf.level) nt.level = nf.level + 1;
                    });
                  }
                  const byLevel = new Map();
                  nodes.forEach(n => {
                    if (!byLevel.has(n.level)) byLevel.set(n.level, []);
                    byLevel.get(n.level).push(n);
                  });
                  const levels = Array.from(byLevel.keys()).sort((a,b) => a - b);
                  const nodeW = 156, nodeH = 48, gapX = 52, gapY = 72;
                  let maxPerLvl = 1;
                  levels.forEach(lv => { maxPerLvl = Math.max(maxPerLvl, byLevel.get(lv).length); });
                  const totalW = isLR
                    ? Math.max(360, levels.length * (nodeW + gapX) + 40)
                    : Math.max(360, maxPerLvl * (nodeW + gapX) + 40);
                  const totalH = isLR
                    ? Math.max(240, maxPerLvl * (nodeH + gapY) + 40)
                    : Math.max(240, levels.length * (nodeH + gapY) + 40);

                  levels.forEach((lv, li) => {
                    const arr = byLevel.get(lv);
                    arr.forEach((n, idx) => {
                      if (isLR) {
                        n.x = 30 + li * (nodeW + gapX) + nodeW / 2;
                        const span = arr.length * (nodeH + gapY);
                        n.y = (totalH - span) / 2 + idx * (nodeH + gapY) + nodeH / 2 + gapY / 2;
                      } else {
                        const span = arr.length * (nodeW + gapX);
                        n.x = (totalW - span) / 2 + idx * (nodeW + gapX) + nodeW / 2 + gapX / 2;
                        n.y = 30 + li * (nodeH + gapY) + nodeH / 2;
                      }
                    });
                  });

                  let svg = '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ' + totalW + ' ' + totalH + '" width="' + totalW + '" height="' + totalH + '">';
                  svg += '<defs><marker id="arrow" markerWidth="10" markerHeight="7" refX="9" refY="3.5" orient="auto"><polygon points="0 0, 10 3.5, 0 7" fill="$accent"/></marker></defs>';
                  edges.forEach(e => {
                    const a = nodes.get(e.from), b = nodes.get(e.to);
                    if (!a || !b) return;
                    const x1 = isLR ? a.x + nodeW / 2 : a.x;
                    const y1 = isLR ? a.y : a.y + nodeH / 2;
                    const x2 = isLR ? b.x - nodeW / 2 : b.x;
                    const y2 = isLR ? b.y : b.y - nodeH / 2;
                    const mx = (x1 + x2) / 2, my = (y1 + y2) / 2;
                    svg += '<path d="M ' + x1 + ' ' + y1 + ' Q ' + mx + ' ' + y1 + ' ' + x2 + ' ' + y2 + '" fill="none" stroke="$accent" stroke-width="2" marker-end="url(#arrow)"/>';
                    if (e.label) {
                      svg += '<rect x="' + (mx - 34) + '" y="' + (my - 11) + '" width="68" height="20" rx="6" fill="$bg"/>';
                      svg += '<text x="' + mx + '" y="' + (my + 3) + '" text-anchor="middle" fill="$fg" font-size="11">' + esc(e.label) + '</text>';
                    }
                  });
                  nodes.forEach(n => {
                    const rx = n.shape === 'round' ? 24 : 12;
                    if (n.shape === 'diamond') {
                      const pts = n.x + ',' + (n.y - nodeH / 2 - 4) + ' ' + (n.x + nodeW / 2 + 4) + ',' + n.y + ' ' + n.x + ',' + (n.y + nodeH / 2 + 4) + ' ' + (n.x - nodeW / 2 - 4) + ',' + n.y;
                      svg += '<polygon points="' + pts + '" fill="$card" stroke="$accent" stroke-width="1.8"/>';
                    } else {
                      svg += '<rect x="' + (n.x - nodeW / 2) + '" y="' + (n.y - nodeH / 2) + '" width="' + nodeW + '" height="' + nodeH + '" rx="' + rx + '" fill="$card" stroke="$accent" stroke-width="1.8"/>';
                    }
                    const txt = n.label.length > 20 ? n.label.slice(0, 19) + '…' : n.label;
                    svg += '<text x="' + n.x + '" y="' + (n.y + 5) + '" text-anchor="middle" fill="$fg" font-size="13" font-weight="600">' + esc(txt) + '</text>';
                  });
                  svg += '</svg>';
                  stage.innerHTML = svg;
                })();
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    if (lang == "svg" || code.trimStart().lowercase().startsWith("<svg")) {
        return """
            <!doctype html>
            <html>
            <head>
              <meta charset="utf-8"/>
              $SANDBOX_CSP_META
              <meta name="viewport" content="width=device-width,initial-scale=1"/>
              <style>
                body { margin: 0; padding: 20px; background: $bg; color: $fg; display: flex; align-items: center; justify-content: center; min-height: 85vh; }
                svg { max-width: 100%; height: auto; }
              </style>
            </head>
            <body>$code</body>
            </html>
        """.trimIndent()
    }

    val lower = code.trimStart().lowercase()
    if (lower.startsWith("<!doctype html") || lower.startsWith("<html")) {
        return injectOfflineCsp(code)
    }

    return """
        <!doctype html>
        <html>
        <head>
          <meta charset="utf-8"/>
          $SANDBOX_CSP_META
          <meta name="viewport" content="width=device-width,initial-scale=1"/>
          <style>
            body { margin: 0; padding: 16px; background: $bg; color: $fg; font-family: system-ui, -apple-system, sans-serif; }
          </style>
        </head>
        <body>
          $code
        </body>
        </html>
    """.trimIndent()
}
