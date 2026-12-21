@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.nucleus.rupiku.ui.intro

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nucleus.rupiku.ui.components.IntroCardBoundsTransform
import com.nucleus.rupiku.ui.components.LocalIntroVisibilityScope
import com.nucleus.rupiku.ui.components.LocalSharedTransitionScope
import com.nucleus.rupiku.ui.components.RupiKuBackground
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlinx.coroutines.delay

/**
 * Intro aplikasi berdurasi 3 detik (mode terang dengan Background - Light.png):
 * Blank → muncul teks "RupiKu" → morph → 3 kartu muncul satu per satu + slogan "Catat keuanganmu tanpa ribet".
 * Saat menuju Login, 3 kartu terhubung lewat Shared Element; saat menuju Beranda, kartu memudar halus.
 */
@Composable
fun AppIntroScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 0: Blank, 1: Wordmark, 2: Morph + Kartu Kuning, 3: Kartu Biru, 4: Kartu Navy, 5: Slogan
    var stage by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        delay(280)
        stage = 1
        delay(920)
        stage = 2
        delay(200)
        stage = 3
        delay(200)
        stage = 4
        delay(240)
        stage = 5
        delay(1160)
        onFinished()
    }

    // Wordmark morph: fades/scales in at stage 1, morphs out (scale up + blur + fade) at stage >= 2
    val wordmarkAlpha by animateFloatAsState(
        targetValue = if (stage == 1) 1f else 0f,
        animationSpec = tween(durationMillis = if (stage == 1) 420 else 360, easing = FastOutSlowInEasing),
        label = "intro_wordmark_alpha",
    )
    val wordmarkScale by animateFloatAsState(
        targetValue = when {
            stage == 0 -> 0.84f
            stage == 1 -> 1f
            else -> 1.18f
        },
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "intro_wordmark_scale",
    )
    val wordmarkBlur by animateDpAsState(
        targetValue = if (stage == 1) 0.dp else 9.dp,
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "intro_wordmark_blur",
    )

    val sloganAlpha by animateFloatAsState(
        targetValue = if (stage >= 5) 1f else 0f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "intro_slogan_alpha",
    )
    val sloganOffsetY by animateDpAsState(
        targetValue = if (stage >= 5) 0.dp else 14.dp,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "intro_slogan_offset",
    )

    RupiKuBackground(modifier) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // Stage 1: Bold "RupiKu" wordmark that morphs into the 3 cards
            Text(
                text = "RupiKu",
                style = RupiKuText.Display36.copy(fontSize = 42.sp, fontWeight = FontWeight.ExtraBold),
                color = RupiKuColors.BrandText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .graphicsLayer {
                        alpha = wordmarkAlpha
                        scaleX = wordmarkScale
                        scaleY = wordmarkScale
                    }
                    .blur(wordmarkBlur, edgeTreatment = BlurredEdgeTreatment.Unbounded),
            )

            // Stages 2-5: Staggered 3 wallet cards + slogan underneath
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xxl),
            ) {
                IntroCardStack(
                    showYellow = stage >= 2,
                    showBlue = stage >= 3,
                    showNavy = stage >= 4,
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .offset(y = sloganOffsetY)
                        .graphicsLayer { alpha = sloganAlpha },
                ) {
                    Text(
                        text = "RupiKu",
                        style = RupiKuText.Title24.copy(fontWeight = FontWeight.ExtraBold),
                        color = RupiKuColors.BrandText,
                    )
                    Text(
                        text = "Catat keuanganmu tanpa ribet",
                        style = RupiKuText.Label14.copy(fontWeight = FontWeight.Medium),
                        color = RupiKuColors.NavInactive,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun IntroCardStack(
    showYellow: Boolean,
    showBlue: Boolean,
    showNavy: Boolean,
) {
    val sharedScope = LocalSharedTransitionScope.current
    val introScope = LocalIntroVisibilityScope.current
    val shape = RoundedCornerShape(20.dp)

    val cardSpring = spring<Float>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
    val yellowAlpha by animateFloatAsState(if (showYellow) 1f else 0f, tween(340), label = "yellow_alpha")
    val yellowScale by animateFloatAsState(if (showYellow) 1f else 0.78f, cardSpring, label = "yellow_scale")
    val yellowOffsetY by animateDpAsState(if (showYellow) 0.dp else 28.dp, tween(400, easing = FastOutSlowInEasing), label = "yellow_y")

    val blueAlpha by animateFloatAsState(if (showBlue) 1f else 0f, tween(340), label = "blue_alpha")
    val blueScale by animateFloatAsState(if (showBlue) 1f else 0.78f, cardSpring, label = "blue_scale")
    val blueOffsetY by animateDpAsState(if (showBlue) 20.dp else 48.dp, tween(400, easing = FastOutSlowInEasing), label = "blue_y")

    val navyAlpha by animateFloatAsState(if (showNavy) 1f else 0f, tween(340), label = "navy_alpha")
    val navyScale by animateFloatAsState(if (showNavy) 1f else 0.78f, cardSpring, label = "navy_scale")
    val navyOffsetY by animateDpAsState(if (showNavy) 42.dp else 72.dp, tween(420, easing = FastOutSlowInEasing), label = "navy_y")

    @Composable
    fun Modifier.introShared(key: String): Modifier =
        if (sharedScope != null && introScope != null) {
            with(sharedScope) {
                sharedElement(
                    sharedContentState = rememberSharedContentState(key = key),
                    animatedVisibilityScope = introScope,
                    boundsTransform = IntroCardBoundsTransform,
                )
            }
        } else {
            this
        }

    Box(Modifier.size(216.dp, 160.dp), contentAlignment = Alignment.TopCenter) {
        // Card 1: Yellow (Tunai)
        Box(
            Modifier
                .offset(y = yellowOffsetY)
                .width(172.dp)
                .height(94.dp)
                .introShared(SharedTransitionKeys.INTRO_CARD_YELLOW)
                .graphicsLayer {
                    alpha = yellowAlpha
                    scaleX = yellowScale
                    scaleY = yellowScale
                }
                .rotate(-7f)
                .shadow(10.dp, shape, ambientColor = RupiKuColors.BlueDark.copy(alpha = 0.14f), spotColor = RupiKuColors.BlueDark.copy(alpha = 0.14f))
                .clip(shape)
                .background(RupiKuColors.Yellow),
        )

        // Card 2: Blue (Dompet digital)
        Box(
            Modifier
                .offset(y = blueOffsetY)
                .width(184.dp)
                .height(98.dp)
                .introShared(SharedTransitionKeys.INTRO_CARD_BLUE)
                .graphicsLayer {
                    alpha = blueAlpha
                    scaleX = blueScale
                    scaleY = blueScale
                }
                .rotate(4f)
                .shadow(12.dp, shape, ambientColor = RupiKuColors.BlueLight.copy(alpha = 0.24f), spotColor = RupiKuColors.BlueLight.copy(alpha = 0.24f))
                .clip(shape)
                .background(RupiKuColors.BlueLight),
        )

        // Card 3: Navy (Front Card)
        Column(
            Modifier
                .offset(y = navyOffsetY)
                .width(204.dp)
                .height(110.dp)
                .introShared(SharedTransitionKeys.INTRO_CARD_NAVY)
                .graphicsLayer {
                    alpha = navyAlpha
                    scaleX = navyScale
                    scaleY = navyScale
                }
                .shadow(18.dp, shape, ambientColor = RupiKuColors.BlueDark.copy(alpha = 0.28f), spotColor = RupiKuColors.BlueDark.copy(alpha = 0.28f))
                .clip(shape)
                .background(RupiKuColors.BlueDark)
                .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Total aset", style = RupiKuText.Small12, color = Color.White.copy(alpha = 0.72f))
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(RupiKuColors.PocketChip)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF8FD3A8)))
                    Text("RupiKu", style = RupiKuText.Small12.copy(fontSize = 10.sp), color = RupiKuColors.WhiteStatic)
                }
            }
            Text("Rp3.090.000", style = RupiKuText.Title18, color = RupiKuColors.WhiteStatic)
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun AppIntroPreview() = RupiKuTheme { AppIntroScreen(onFinished = {}) }
