package com.mrx7014.aivo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.core.preferences.ThemeMode
import com.mrx7014.aivo.ui.theme.AivoTheme

@Composable
private fun Phase4PolishSample(
    isRtl: Boolean = false,
    reduceMotion: Boolean = false
) {
    CompositionLocalProvider(
        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalReduceMotion provides reduceMotion
    ) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isRtl) "معاينة الخط العربي IBM Plex Sans Arabic مع تباعد أسطر مريح" else "Skeleton loaders & single action color",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isRtl) {
                        "تظهر الحركات والأحرف العربية بوضوح تام دون قص، مع إبقاء الكود البرمجي باتجاه يسار-يمين وبخط أحادي العرض."
                    } else {
                        "Neutral surfaces keep focus on the single primary action button while skeletons replace spinners."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ModelCardSkeleton()
                MessageStreamingSkeleton()

                Spacer(modifier = Modifier.height(4.dp))

                // One-hand bottom dock sample (Search + primary CTA)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = "",
                        onValueChange = {},
                        placeholder = {
                            Text(
                                text = if (isRtl) "ابحث في المحادثات…" else "Search chats…",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {},
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.heightIn(min = 52.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (isRtl) "جديد" else "New")
                    }
                }
            }
        }
    }
}

@Preview(name = "Phase4 Narrow 360dp Light", widthDp = 360, showBackground = true)
@Composable
private fun Phase4PreviewNarrowLight() {
    AivoTheme(themeMode = ThemeMode.LIGHT) { Phase4PolishSample(isRtl = false) }
}

@Preview(name = "Phase4 Arabic RTL 1.5x Dark", widthDp = 360, fontScale = 1.5f, showBackground = true)
@Composable
private fun Phase4PreviewArabicLargeDark() {
    AivoTheme(themeMode = ThemeMode.DARK) { Phase4PolishSample(isRtl = true) }
}

@Preview(name = "Phase4 Wide 840dp AMOLED ReduceMotion", widthDp = 840, showBackground = true)
@Composable
private fun Phase4PreviewWideAmoled() {
    AivoTheme(themeMode = ThemeMode.AMOLED) { Phase4PolishSample(isRtl = false, reduceMotion = true) }
}

@Preview(name = "Phase4 Uncensored Arabic RTL", widthDp = 360, showBackground = true)
@Composable
private fun Phase4PreviewUncensoredArabic() {
    AivoTheme(themeMode = ThemeMode.DARK, uncensoredMode = true) { Phase4PolishSample(isRtl = true) }
}
