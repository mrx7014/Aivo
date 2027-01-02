package com.mrx7014.aivo.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mrx7014.aivo.ui.theme.DarkwebBorder
import com.mrx7014.aivo.ui.theme.DarkwebSurface
import com.mrx7014.aivo.ui.theme.DarkwebSurfaceLow
import com.mrx7014.aivo.ui.theme.LocalUncensoredMode

@Composable
fun rememberSkeletonBrush(): Brush {
    val isUncensored = LocalUncensoredMode.current
    val reduceMotion = LocalReduceMotion.current || rememberReduceMotion()
    val baseColor = if (isUncensored) {
        DarkwebSurfaceLow
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val highlightColor = if (isUncensored) {
        DarkwebBorder.copy(alpha = 0.75f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    if (reduceMotion) {
        return Brush.linearGradient(listOf(baseColor, baseColor))
    }

    val transition = rememberInfiniteTransition(label = "aivo_skeleton_shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    return Brush.linearGradient(
        colors = listOf(baseColor, highlightColor, baseColor),
        start = Offset(shift, 0f),
        end = Offset(shift + 320f, 160f)
    )
}

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    brush: Brush = rememberSkeletonBrush()
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
    )
}

@Composable
fun ChatListSkeleton(
    itemCount: Int = 6,
    extraBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val isUncensored = LocalUncensoredMode.current
    val brush = rememberSkeletonBrush()
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 96.dp + extraBottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        userScrollEnabled = false
    ) {
        items(itemCount) {
            Card(
                shape = RoundedCornerShape(if (isUncensored) 10.dp else 20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isUncensored) DarkwebSurface.copy(alpha = 0.88f)
                    else MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = if (isUncensored) BorderStroke(1.dp, DarkwebBorder) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonBox(modifier = Modifier.size(40.dp), shape = CircleShape, brush = brush)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SkeletonBox(modifier = Modifier.fillMaxWidth(0.68f).height(14.dp), brush = brush)
                        SkeletonBox(modifier = Modifier.fillMaxWidth(0.42f).height(11.dp), brush = brush)
                    }
                    SkeletonBox(modifier = Modifier.width(36.dp).height(11.dp), brush = brush)
                }
            }
        }
    }
}

@Composable
fun ModelCardSkeleton(
    brush: Brush = rememberSkeletonBrush(),
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SkeletonBox(modifier = Modifier.size(42.dp), shape = CircleShape, brush = brush)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.62f).height(15.dp), brush = brush)
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.38f).height(11.dp), brush = brush)
                }
                SkeletonBox(modifier = Modifier.size(28.dp), shape = CircleShape, brush = brush)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBox(modifier = Modifier.width(76.dp).height(24.dp), shape = RoundedCornerShape(10.dp), brush = brush)
                SkeletonBox(modifier = Modifier.width(58.dp).height(24.dp), shape = RoundedCornerShape(10.dp), brush = brush)
                SkeletonBox(modifier = Modifier.width(68.dp).height(24.dp), shape = RoundedCornerShape(10.dp), brush = brush)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(modifier = Modifier.width(108.dp).height(38.dp), shape = RoundedCornerShape(99.dp), brush = brush)
                SkeletonBox(modifier = Modifier.width(72.dp).height(22.dp), brush = brush)
            }
        }
    }
}

@Composable
fun SpaceListSkeleton(
    itemCount: Int = 4,
    modifier: Modifier = Modifier
) {
    val brush = rememberSkeletonBrush()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(itemCount) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonBox(modifier = Modifier.size(38.dp), shape = CircleShape, brush = brush)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        SkeletonBox(modifier = Modifier.fillMaxWidth(0.58f).height(14.dp), brush = brush)
                        SkeletonBox(modifier = Modifier.fillMaxWidth(0.84f).height(11.dp), brush = brush)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SkeletonBox(modifier = Modifier.width(54.dp).height(18.dp), shape = RoundedCornerShape(8.dp), brush = brush)
                            SkeletonBox(modifier = Modifier.width(46.dp).height(18.dp), shape = RoundedCornerShape(8.dp), brush = brush)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavedLibrarySkeleton(
    itemCount: Int = 4,
    modifier: Modifier = Modifier
) {
    val brush = rememberSkeletonBrush()
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = false
    ) {
        items(itemCount) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkeletonBox(modifier = Modifier.width(64.dp).height(22.dp), shape = RoundedCornerShape(8.dp), brush = brush)
                        SkeletonBox(modifier = Modifier.weight(1f).height(14.dp), brush = brush)
                    }
                    SkeletonBox(modifier = Modifier.fillMaxWidth().height(12.dp), brush = brush)
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.85f).height(12.dp), brush = brush)
                    SkeletonBox(modifier = Modifier.fillMaxWidth(0.55f).height(12.dp), brush = brush)
                }
            }
        }
    }
}

@Composable
fun MessageStreamingSkeleton(
    modifier: Modifier = Modifier
) {
    val brush = rememberSkeletonBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SkeletonBox(modifier = Modifier.fillMaxWidth(0.92f).height(13.dp), brush = brush)
        SkeletonBox(modifier = Modifier.fillMaxWidth(0.76f).height(13.dp), brush = brush)
        SkeletonBox(modifier = Modifier.fillMaxWidth(0.48f).height(13.dp), brush = brush)
    }
}
