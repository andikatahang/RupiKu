package com.nucleus.rupiku.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Status pemuatan data seragam untuk semua layar daftar (Fase 4 Room/Repository & panggilan async). */
enum class DataLoadStatus { LOADING, ERROR, CONTENT }

private val MorphEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val MorphPillSpring = CubicBezierEasing(0.22f, 1.25f, 0.36f, 1f)

/**
 * Kontainer seragam untuk menangani data yang sedang dimuat (Skeleton Shimmer), gagal dimuat
 * (transisi morph langsung dari skeleton → kartu error + tombol Coba lagi), atau sudah tampil.
 */
@Composable
fun DataLoadContainer(
    status: DataLoadStatus,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    errorTitle: String = "Data gagal dimuat",
    errorMessage: String = "Terjadi kendala saat membaca catatan.\nKetuk tombol di bawah untuk memuat ulang.",
    retryLabel: String = "Coba lagi",
    content: @Composable () -> Unit,
) {
    AnimatedContent(
        targetState = status == DataLoadStatus.CONTENT,
        modifier = modifier,
        transitionSpec = {
            fadeIn(tween(260, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(tween(180, easing = FastOutSlowInEasing))
        },
        label = "data_load_container",
    ) { isContent ->
        if (isContent) {
            content()
        } else {
            SkeletonErrorMorph(
                isError = status == DataLoadStatus.ERROR,
                onRetry = onRetry,
                errorTitle = errorTitle,
                errorMessage = errorMessage,
                retryLabel = retryLabel,
            )
        }
    }
}

/**
 * Komponen transisi morph kontinu dari 3 baris Skeleton Shimmer menjadi kartu status gagal:
 * - Baris skeleton atas & bawah menyatu masuk ke tengah dan memudar.
 * - Kartu tengah mengembang menjadi panel error bertepi merah lembut.
 * - Lingkaran abu skeleton di kiri meluncur ke tengah atas menjadi lingkaran ikon '!' merah + getar singkat.
 * - Saat [onRetry] ditekan dan [isError] kembali false, seluruh elemen morph balik mulus ke skeleton shimmer.
 */
@Composable
fun SkeletonErrorMorph(
    isError: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    errorTitle: String = "Data gagal dimuat",
    errorMessage: String = "Terjadi kendala saat membaca catatan.\nKetuk tombol di bawah untuk memuat ulang.",
    retryLabel: String = "Coba lagi",
) {
    val density = LocalDensity.current
    val shimmerBrush = rememberShimmerBrush()
    val morphDuration = if (isError) 480 else 440

    val sideAlpha by animateFloatAsState(
        targetValue = if (isError) 0f else 1f,
        animationSpec = tween(durationMillis = if (isError) 240 else 360, easing = MorphEaseOut),
        label = "skel_side_alpha",
    )
    val sideScale by animateFloatAsState(
        targetValue = if (isError) 0.92f else 1f,
        animationSpec = tween(durationMillis = 360, easing = MorphEaseOut),
        label = "skel_side_scale",
    )
    val topRowShiftY by animateDpAsState(
        targetValue = if (isError) 56.dp else 0.dp,
        animationSpec = tween(durationMillis = 360, easing = MorphEaseOut),
        label = "skel_top_shift",
    )
    val bottomRowShiftY by animateDpAsState(
        targetValue = if (isError) (-44).dp else 0.dp,
        animationSpec = tween(durationMillis = 360, easing = MorphEaseOut),
        label = "skel_bottom_shift",
    )

    val heroTop by animateDpAsState(
        targetValue = if (isError) 8.dp else 74.dp,
        animationSpec = tween(durationMillis = morphDuration, easing = MorphEaseOut),
        label = "hero_top",
    )
    val heroHeight by animateDpAsState(
        targetValue = if (isError) 226.dp else 62.dp,
        animationSpec = tween(durationMillis = morphDuration, easing = MorphEaseOut),
        label = "hero_height",
    )
    val heroCorner by animateDpAsState(
        targetValue = if (isError) 22.dp else 16.dp,
        animationSpec = tween(durationMillis = morphDuration, easing = MorphEaseOut),
        label = "hero_corner",
    )
    val heroBorder by animateColorAsState(
        targetValue = if (isError) RupiKuColors.Error.copy(alpha = 0.22f) else RupiKuColors.RowDivider,
        animationSpec = tween(durationMillis = 320),
        label = "hero_border",
    )
    val heroBg by animateColorAsState(
        targetValue = if (isError) {
            if (RupiKuColors.isDark) RupiKuColors.ErrorTint else Color(0xFFFFFDFD)
        } else {
            RupiKuColors.White
        },
        animationSpec = tween(durationMillis = 320),
        label = "hero_bg",
    )
    val heroElevation by animateDpAsState(
        targetValue = if (isError) 6.dp else 0.dp,
        animationSpec = tween(durationMillis = 320),
        label = "hero_elevation",
    )

    val circleSize by animateDpAsState(
        targetValue = if (isError) 48.dp else 36.dp,
        animationSpec = tween(durationMillis = morphDuration, easing = MorphEaseOut),
        label = "hero_circle_size",
    )
    val circleTop by animateDpAsState(
        targetValue = if (isError) 20.dp else 13.dp,
        animationSpec = tween(durationMillis = morphDuration, easing = MorphEaseOut),
        label = "hero_circle_top",
    )
    val circleErrorAlpha by animateFloatAsState(
        targetValue = if (isError) 1f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "hero_circle_err_tint",
    )
    val alertIconAlpha by animateFloatAsState(
        targetValue = if (isError) 1f else 0f,
        animationSpec = tween(durationMillis = 220, delayMillis = if (isError) 200 else 0),
        label = "hero_alert_alpha",
    )
    val heroSkelAlpha by animateFloatAsState(
        targetValue = if (isError) 0f else 1f,
        animationSpec = tween(durationMillis = if (isError) 150 else 220, delayMillis = if (isError) 0 else 150),
        label = "hero_skel_text_alpha",
    )
    val errCopyAlpha by animateFloatAsState(
        targetValue = if (isError) 1f else 0f,
        animationSpec = tween(durationMillis = if (isError) 260 else 140, delayMillis = if (isError) 180 else 0),
        label = "hero_err_copy_alpha",
    )
    val errCopyShiftY by animateDpAsState(
        targetValue = if (isError) 0.dp else 10.dp,
        animationSpec = tween(durationMillis = 320, delayMillis = if (isError) 160 else 0, easing = MorphEaseOut),
        label = "hero_err_copy_shift",
    )
    val retryAlpha by animateFloatAsState(
        targetValue = if (isError) 1f else 0f,
        animationSpec = tween(durationMillis = if (isError) 260 else 140, delayMillis = if (isError) 240 else 0),
        label = "hero_retry_alpha",
    )
    val retryScale by animateFloatAsState(
        targetValue = if (isError) 1f else 0.86f,
        animationSpec = tween(durationMillis = 340, delayMillis = if (isError) 220 else 0, easing = MorphPillSpring),
        label = "hero_retry_scale",
    )
    val retryShiftY by animateDpAsState(
        targetValue = if (isError) 0.dp else 14.dp,
        animationSpec = tween(durationMillis = 340, delayMillis = if (isError) 220 else 0, easing = MorphEaseOut),
        label = "hero_retry_shift",
    )

    val alertShakePx = remember { Animatable(0f) }
    LaunchedEffect(isError) {
        if (isError) {
            delay(320L)
            val d5 = with(density) { 5.dp.toPx() }
            val d3 = with(density) { 3.dp.toPx() }
            val d2 = with(density) { 2.dp.toPx() }
            alertShakePx.snapTo(0f)
            alertShakePx.animateTo(-d5, tween(70, easing = FastOutSlowInEasing))
            alertShakePx.animateTo(d5, tween(80, easing = FastOutSlowInEasing))
            alertShakePx.animateTo(-d3, tween(75, easing = FastOutSlowInEasing))
            alertShakePx.animateTo(d2, tween(70, easing = FastOutSlowInEasing))
            alertShakePx.animateTo(0f, tween(70, easing = FastOutSlowInEasing))
        } else {
            alertShakePx.snapTo(0f)
        }
    }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(246.dp),
    ) {
        val cardWidth = maxWidth
        val circleLeft by animateDpAsState(
            targetValue = if (isError) ((cardWidth - 48.dp) / 2f).coerceAtLeast(12.dp) else 12.dp,
            animationSpec = tween(durationMillis = morphDuration, easing = MorphEaseOut),
            label = "hero_circle_left",
        )

        // Baris skeleton atas (menyatu masuk ke tengah saat gagal)
        if (sideAlpha > 0.01f) {
            SkeletonCardRow(
                shimmerBrush = shimmerBrush,
                titleWidth = 96.dp,
                subtitleWidth = 140.dp,
                amountWidth = 56.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = sideAlpha
                        scaleX = sideScale
                        scaleY = sideScale
                        translationY = topRowShiftY.toPx()
                    },
            )
            // Baris skeleton bawah (menyatu masuk ke tengah saat gagal)
            SkeletonCardRow(
                shimmerBrush = shimmerBrush,
                titleWidth = 84.dp,
                subtitleWidth = 128.dp,
                amountWidth = 62.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = 148.dp)
                    .graphicsLayer {
                        alpha = sideAlpha
                        scaleX = sideScale
                        scaleY = sideScale
                        translationY = bottomRowShiftY.toPx()
                    },
            )
        }

        // Kartu tengah (Hero Morph): baris skeleton -> kartu error lengkap
        val heroShape = RoundedCornerShape(heroCorner)
        Box(
            Modifier
                .fillMaxWidth()
                .offset(y = heroTop)
                .height(heroHeight)
                .shadow(
                    elevation = heroElevation,
                    shape = heroShape,
                    ambientColor = RupiKuColors.Error.copy(alpha = 0.14f),
                    spotColor = RupiKuColors.Error.copy(alpha = 0.14f),
                )
                .clip(heroShape)
                .background(heroBg)
                .border(1.dp, heroBorder, heroShape),
        ) {
            // Lingkaran ikon morph: abu shimmer kiri -> lingkaran merah alert di tengah atas
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            x = (circleLeft.toPx() + alertShakePx.value).roundToInt(),
                            y = circleTop.toPx().roundToInt(),
                        )
                    }
                    .size(circleSize)
                    .clip(CircleShape)
                    .background(shimmerBrush)
                    .background(RupiKuColors.ErrorTint.copy(alpha = circleErrorAlpha)),
                contentAlignment = Alignment.Center,
            ) {
                if (alertIconAlpha > 0.01f) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = errorTitle,
                        tint = RupiKuColors.Error,
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer { alpha = alertIconAlpha },
                    )
                }
            }

            // Bar teks skeleton di dalam kartu tengah (memudar saat mengembang jadi error)
            if (heroSkelAlpha > 0.01f) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 58.dp, end = 12.dp, top = 16.dp)
                        .graphicsLayer { alpha = heroSkelAlpha },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.width(108.dp).height(11.dp).clip(CircleShape).background(shimmerBrush))
                        Box(Modifier.width(142.dp).height(9.dp).clip(CircleShape).background(shimmerBrush))
                    }
                    Box(Modifier.width(56.dp).height(12.dp).clip(CircleShape).background(shimmerBrush))
                }
            }

            // Judul & keterangan error (muncul halus di bawah lingkaran merah)
            if (errCopyAlpha > 0.01f) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 80.dp)
                        .graphicsLayer {
                            alpha = errCopyAlpha
                            translationY = errCopyShiftY.toPx()
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = errorTitle,
                        style = RupiKuText.Title16.copy(fontWeight = FontWeight.Bold),
                        color = RupiKuColors.Ink,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = errorMessage,
                        style = RupiKuText.Caption13,
                        color = RupiKuColors.Secondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Tombol pil "Coba lagi" muncul mulus di bagian bawah kartu error
            if (retryAlpha > 0.01f) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp)
                        .width(160.dp)
                        .graphicsLayer {
                            alpha = retryAlpha
                            scaleX = retryScale
                            scaleY = retryScale
                            translationY = retryShiftY.toPx()
                        },
                ) {
                    PrimaryButton(
                        text = retryLabel,
                        onClick = onRetry,
                        enabled = isError,
                    )
                }
            }
        }
    }
}

@Composable
private fun SkeletonCardRow(
    shimmerBrush: Brush,
    titleWidth: androidx.compose.ui.unit.Dp,
    subtitleWidth: androidx.compose.ui.unit.Dp,
    amountWidth: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .height(62.dp)
            .clip(shape)
            .background(RupiKuColors.White)
            .border(1.dp, RupiKuColors.RowDivider, shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(shimmerBrush))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(titleWidth).height(11.dp).clip(CircleShape).background(shimmerBrush))
            Box(Modifier.width(subtitleWidth).height(9.dp).clip(CircleShape).background(shimmerBrush))
        }
        Box(Modifier.width(amountWidth).height(12.dp).clip(CircleShape).background(shimmerBrush))
    }
}

@Composable
private fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "rupiku_skeleton_shimmer")
    val translate by transition.animateFloat(
        initialValue = -320f,
        targetValue = 1100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rupiku_skeleton_offset",
    )
    return Brush.linearGradient(
        colors = listOf(
            RupiKuColors.SkeletonBase,
            RupiKuColors.SkeletonHighlight,
            RupiKuColors.SkeletonBase,
        ),
        start = Offset(translate, 0f),
        end = Offset(translate + 320f, 120f),
    )
}

@Preview(showBackground = true)
@Composable
private fun SkeletonLoadingPreview() = RupiKuTheme {
    Box(Modifier.background(RupiKuColors.White).padding(RupiKuTokens.Space.Screen)) {
        SkeletonErrorMorph(isError = false, onRetry = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun SkeletonErrorPreview() = RupiKuTheme {
    Box(Modifier.background(RupiKuColors.White).padding(RupiKuTokens.Space.Screen)) {
        SkeletonErrorMorph(isError = true, onRetry = {})
    }
}
