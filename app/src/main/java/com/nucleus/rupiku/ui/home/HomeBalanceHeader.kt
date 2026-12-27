package com.nucleus.rupiku.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.DataLoadStatus
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.components.PillStyle
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun HomeTopBar(
    state: HomeUiState,
    hidden: Boolean,
    collapseProgress: Float,
    onToggleHidden: () -> Unit,
    onEvent: (HomeEvent) -> Unit,
) {
    val compactAlpha = ((collapseProgress - 0.35f) / 0.55f).coerceIn(0f, 1f)
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            Box(
                Modifier
                    .size(RupiKuTokens.Size.Avatar)
                    .clip(CircleShape)
                    .background(RupiKuColors.GlassFill)
                    .border(1.dp, RupiKuColors.GlassBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(state.user.initial, style = RupiKuText.Title20.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.HeaderText)
            }
            if (compactAlpha > 0.01f && state.loadStatus == DataLoadStatus.CONTENT) {
                val toggleInteraction = remember { MutableInteractionSource() }
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .graphicsLayer {
                            alpha = compactAlpha
                            translationY = (1f - compactAlpha) * 6.dp.toPx()
                        }
                        .then(
                            if (!state.isEmpty && compactAlpha > 0.4f) {
                                Modifier.clickable(
                                    interactionSource = toggleInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClickLabel = if (hidden) "Tampilkan saldo" else "Sembunyikan saldo",
                                    onClick = onToggleHidden,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Text(
                        "Total aset",
                        style = RupiKuText.Small12,
                        color = RupiKuColors.GlassText,
                        maxLines = 1,
                    )
                    MorphingBalanceText(
                        amountText = state.totalAssets.toRupiah(),
                        hidden = hidden,
                        textStyle = RupiKuText.Title16.copy(fontWeight = FontWeight.Bold),
                        color = RupiKuColors.HeaderText,
                    )
                }
            }
        }
        PillButton(
            text = "Tanya RupiKu",
            onClick = { onEvent(HomeEvent.AssistantClicked) },
            style = PillStyle.Glass,
            leading = {
                Image(
                    painter = painterResource(R.drawable.ic_maskot_chatbot),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            },
        )
    }
}

@Composable
internal fun ExpandedBalanceBlock(
    state: HomeUiState,
    hidden: Boolean,
    onToggleHidden: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(top = RupiKuTokens.Space.Lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Total aset", style = RupiKuText.Body15, color = RupiKuColors.GlassText)
        Row(
            Modifier.padding(top = RupiKuTokens.Space.Xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            MorphingBalanceText(
                amountText = state.totalAssets.toRupiah(),
                hidden = hidden,
            )
            if (!state.isEmpty) {
                Box(
                    Modifier
                        .size(RupiKuTokens.Size.MinTouch)
                        .clip(CircleShape)
                        .squishyClickable(isCircle = true, onClick = onToggleHidden),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = hidden,
                        transitionSpec = {
                            (scaleIn(tween(220), initialScale = 0.7f) + fadeIn(tween(220))) togetherWith
                                (scaleOut(tween(180), targetScale = 0.7f) + fadeOut(tween(180)))
                        },
                        label = "balance_visibility_icon",
                    ) { isHidden ->
                        Icon(
                            if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (isHidden) "Tampilkan saldo" else "Sembunyikan saldo",
                            tint = RupiKuColors.GlassText,
                        )
                    }
                }
            }
        }
        if (state.isEmpty) {
            Text(
                "Belum ada kantong",
                style = RupiKuText.Caption13,
                color = RupiKuColors.GlassText,
                modifier = Modifier.padding(top = RupiKuTokens.Space.Xs),
            )
        }
    }
}

@Composable
internal fun MorphingBalanceText(
    amountText: String,
    hidden: Boolean,
    modifier: Modifier = Modifier,
    textStyle: androidx.compose.ui.text.TextStyle = RupiKuText.Display36,
    color: androidx.compose.ui.graphics.Color = RupiKuColors.HeaderText,
) {
    val morph by animateFloatAsState(
        targetValue = if (hidden) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "balance_morph",
    )
    val prefix = when {
        amountText.startsWith("+Rp") -> "+Rp"
        amountText.startsWith("-Rp") -> "-Rp"
        amountText.startsWith("Rp") -> "Rp"
        else -> ""
    }
    val digits = amountText.removePrefix(prefix)
    val masked = "••••••"
    val clamped = morph.coerceIn(0f, 1f)
    val blurRadius = (sin(clamped * PI).toFloat() * 6f).dp
    val digitsAlpha = (1f - clamped * 1.35f).coerceIn(0f, 1f)
    val maskedAlpha = ((clamped - 0.25f) * 1.35f).coerceIn(0f, 1f)
    val digitsScale = 1f - clamped * 0.22f
    val maskedScale = 0.78f + clamped * 0.22f

    Row(
        modifier.clearAndSetSemantics {
            contentDescription = if (hidden) "Saldo disembunyikan" else amountText
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (prefix.isNotEmpty()) {
            Text(if (hidden && (prefix == "+Rp" || prefix == "-Rp")) "Rp" else prefix, style = textStyle, color = color)
        }
        Layout(
            content = {
                Text(
                    digits,
                    style = textStyle,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                        .graphicsLayer {
                            alpha = digitsAlpha
                            scaleX = digitsScale
                            scaleY = digitsScale
                            translationY = -clamped * 6.dp.toPx()
                        },
                )
                Text(
                    masked,
                    style = textStyle,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                        .graphicsLayer {
                            alpha = maskedAlpha
                            scaleX = maskedScale
                            scaleY = maskedScale
                            translationY = (1f - clamped) * 6.dp.toPx()
                        },
                )
            },
        ) { measurables, constraints ->
            val loose = constraints.copy(minWidth = 0)
            val digitsPlaceable = measurables[0].measure(loose)
            val maskedPlaceable = measurables[1].measure(loose)
            val width = (digitsPlaceable.width + (maskedPlaceable.width - digitsPlaceable.width) * clamped)
                .roundToInt()
                .coerceIn(constraints.minWidth, constraints.maxWidth)
            val height = maxOf(digitsPlaceable.height, maskedPlaceable.height)
            layout(width, height) {
                digitsPlaceable.placeRelative(0, (height - digitsPlaceable.height) / 2)
                maskedPlaceable.placeRelative(0, (height - maskedPlaceable.height) / 2)
            }
        }
    }
}
