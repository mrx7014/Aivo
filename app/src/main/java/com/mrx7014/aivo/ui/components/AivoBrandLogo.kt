package com.mrx7014.aivo.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.R
import com.mrx7014.aivo.core.preferences.AppIconVariant

@DrawableRes
fun iconBackgroundDrawable(variant: AppIconVariant): Int = when (variant) {
    AppIconVariant.DEFAULT -> R.drawable.ic_launcher_background
    AppIconVariant.NEO_SPARK -> R.drawable.ic_icon_neo_bg
    AppIconVariant.OBSIDIAN -> R.drawable.ic_icon_obsidian_bg
    AppIconVariant.SOLAR_CORAL -> R.drawable.ic_icon_coral_bg
    AppIconVariant.EMERALD_PULSE -> R.drawable.ic_icon_emerald_bg
    AppIconVariant.ARCTIC_PRISM -> R.drawable.ic_icon_arctic_bg
    AppIconVariant.GOLDEN_AURA -> R.drawable.ic_icon_golden_bg
    AppIconVariant.CRIMSON_EYE -> R.drawable.ic_icon_crimson_bg
    AppIconVariant.XORTRON_CREST -> R.drawable.ic_icon_xortron_bg
}

@DrawableRes
fun iconForegroundDrawable(variant: AppIconVariant): Int = when (variant) {
    AppIconVariant.DEFAULT -> R.drawable.ic_launcher_foreground
    AppIconVariant.NEO_SPARK -> R.drawable.ic_icon_neo_fg
    AppIconVariant.OBSIDIAN -> R.drawable.ic_icon_obsidian_fg
    AppIconVariant.SOLAR_CORAL -> R.drawable.ic_icon_coral_fg
    AppIconVariant.EMERALD_PULSE -> R.drawable.ic_icon_emerald_fg
    AppIconVariant.ARCTIC_PRISM -> R.drawable.ic_icon_arctic_fg
    AppIconVariant.GOLDEN_AURA -> R.drawable.ic_icon_golden_fg
    AppIconVariant.CRIMSON_EYE -> R.drawable.ic_icon_crimson_fg
    AppIconVariant.XORTRON_CREST -> R.drawable.ic_icon_xortron_fg
}

/**
 * Renders an exact layered vector preview of any Aivo launcher icon variant.
 */
@Composable
fun AivoIconPreview(
    variant: AppIconVariant,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(
                if (borderColor != null) Modifier.border(1.5.dp, borderColor, shape)
                else Modifier
            )
    ) {
        Image(
            painter = painterResource(iconBackgroundDrawable(variant)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(iconForegroundDrawable(variant)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}
