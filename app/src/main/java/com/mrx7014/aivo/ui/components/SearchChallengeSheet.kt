package com.mrx7014.aivo.ui.components

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mrx7014.aivo.R
import com.mrx7014.aivo.tools.GoogleSearchWebViewRunner
import com.mrx7014.aivo.tools.SearchChallengeKind
import com.mrx7014.aivo.tools.SearchChallengeRequest

/**
 * Visible interactive WebView sheet presented when Google shows a consent screen or CAPTCHA.
 * Shares the WebView cookie store so once the user completes verification personally,
 * in-chat Google search can proceed normally.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SearchChallengeSheet(
    request: SearchChallengeRequest,
    onCompleted: (Boolean) -> Unit
) {
    Dialog(
        onDismissRequest = { onCompleted(false) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(min = 420.dp, max = 660.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                if (request.kind == SearchChallengeKind.CONSENT) {
                                    R.string.search_challenge_consent_title
                                } else {
                                    R.string.search_challenge_captcha_title
                                }
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.search_challenge_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onCompleted(false) }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_cancel)
                        )
                    }
                }
                HorizontalDivider()

                AndroidView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    factory = { ctx ->
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        WebView(ctx).apply {
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                cacheMode = WebSettings.LOAD_DEFAULT
                                userAgentString = GoogleSearchWebViewRunner.MOBILE_CHROME_UA
                            }
                            cm.setAcceptThirdPartyCookies(this, true)
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    runCatching { cm.flush() }
                                    val finished = url.orEmpty().lowercase()
                                    if (finished.contains("google.com/search?") &&
                                        !finished.contains("/sorry") &&
                                        !finished.contains("consent.google")
                                    ) {
                                        onCompleted(true)
                                    }
                                }
                            }
                            loadUrl(request.url)
                        }
                    }
                )

                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { onCompleted(false) }) {
                        Text(stringResource(R.string.search_challenge_fallback_btn))
                    }
                    Button(
                        onClick = {
                            runCatching { CookieManager.getInstance().flush() }
                            onCompleted(true)
                        }
                    ) {
                        Text(stringResource(R.string.search_challenge_continue_btn))
                    }
                }
            }
        }
    }
}
