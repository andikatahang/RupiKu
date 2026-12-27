package com.nucleus.rupiku.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.BudgetProgressBar
import com.nucleus.rupiku.ui.components.MorphDotIndicator
import com.nucleus.rupiku.ui.components.horizontalSwipe
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/**
 * Kartu kaca Jatah hari ini ringkas (Opsi 2: Swipe Mini-Card):
 * 1 bajet jatah harian per slide (geser/tap/dot-pill morph) + badge ringkas jumlah peringatan di pojok atas.
 */
@Composable
internal fun AllowanceCard(state: HomeUiState, onEvent: (HomeEvent) -> Unit, modifier: Modifier = Modifier) {
    val ring = RupiKuTokens.Home.RingSize
    val stroke = RupiKuTokens.Home.RingStroke
    val offset = RupiKuTokens.Home.RingOffset
    val allowances = state.allowances
    val alertCount = state.alerts.size
    val hasOver = state.alerts.any { it.status == BudgetStatus.OVER }
    var slideIndex by rememberSaveable { mutableIntStateOf(0) }
    var slideDirection by remember { mutableIntStateOf(1) }
    val safeIndex = if (allowances.isEmpty()) 0 else slideIndex.coerceIn(0, allowances.lastIndex)
    val haptic = LocalHapticFeedback.current

    fun goToSlide(target: Int, direction: Int) {
        if (allowances.size <= 1) return
        val next = ((target % allowances.size) + allowances.size) % allowances.size
        if (next != safeIndex) {
            slideDirection = direction
            slideIndex = next
        }
    }

    Column(
        modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(RupiKuColors.GlassFill)
            .border(1.dp, RupiKuColors.GlassBorder, cardShape)
            .drawBehind {
                val half = ring.toPx() / 2
                drawCircle(
                    RupiKuColors.GlassRing, radius = half - stroke.toPx() / 2,
                    center = Offset(size.width + offset.toPx() - ring.toPx() + half, -offset.toPx() + half),
                    style = Stroke(stroke.toPx()),
                )
            }
            .padding(
                start = RupiKuTokens.Space.Lg,
                end = RupiKuTokens.Space.Lg,
                top = RupiKuTokens.Space.Md,
                bottom = RupiKuTokens.Space.Md,
            ),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Jatah hari ini", style = RupiKuText.Label14, color = RupiKuColors.GlassText)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
            ) {
                if (alertCount > 0) {
                    val badgeColor = if (hasOver) RupiKuColors.GlassOver else RupiKuColors.GlassWarning
                    Text(
                        "$alertCount peringatan",
                        style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                        color = badgeColor,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(badgeColor.copy(alpha = 0.12f))
                            .squishyClickable(onClickLabel = "Lihat peringatan bajet") {
                                onEvent(HomeEvent.BudgetClicked)
                            }
                            .padding(horizontal = RupiKuTokens.Space.Sm, vertical = 3.dp),
                    )
                }
                if (!state.isEmpty) {
                    Text(
                        "Lihat bajet",
                        style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold),
                        color = RupiKuColors.BlueLight,
                        modifier = Modifier
                            .heightIn(min = 30.dp)
                            .squishyClickable { onEvent(HomeEvent.BudgetClicked) }
                            .wrapContentHeight(Alignment.CenterVertically),
                    )
                }
            }
        }

        when {
            state.budgets.isEmpty() -> {
                Text(
                    "Belum ada bajet.",
                    style = RupiKuText.Body15.copy(lineHeight = RupiKuText.Body15.fontSize * RupiKuTokens.Home.BodyLineHeight),
                    color = RupiKuColors.HeaderText,
                )
            }
            allowances.isEmpty() -> {
                Text(
                    "Belum ada bajet dengan mode jatah harian aktif.",
                    style = RupiKuText.Caption13,
                    color = RupiKuColors.GlassText,
                )
            }
            else -> {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .then(
                            if (allowances.size > 1) {
                                Modifier
                                    .horizontalSwipe(allowances.size to safeIndex) { dir -> goToSlide(safeIndex + dir, dir) }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClickLabel = "Ganti bajet harian",
                                    ) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        goToSlide(safeIndex + 1, 1)
                                    }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    AnimatedContent(
                        targetState = safeIndex,
                        transitionSpec = {
                            val forward = slideDirection >= 0
                            val slideSpec = tween<IntOffset>(240, easing = FastOutSlowInEasing)
                            val fadeSpec = tween<Float>(180)
                            val enter = slideInHorizontally(slideSpec) { if (forward) it / 4 else -it / 4 } + fadeIn(fadeSpec)
                            val exit = slideOutHorizontally(slideSpec) { if (forward) -it / 4 else it / 4 } + fadeOut(fadeSpec)
                            (enter togetherWith exit).using(SizeTransform(clip = false))
                        },
                        label = "home_allowance_slide",
                    ) { idx ->
                        val budget = allowances[idx.coerceIn(0, allowances.lastIndex)]
                        AllowanceSlideRow(budget)
                    }
                }

                if (allowances.size > 1) {
                    MorphDotIndicator(
                        count = allowances.size,
                        selectedIndex = safeIndex,
                        onSelect = { idx -> goToSlide(idx, if (idx >= safeIndex) 1 else -1) },
                        showArrows = false,
                        activeColor = RupiKuColors.HeaderText,
                        inactiveColor = RupiKuColors.HeaderText.copy(alpha = 0.22f),
                        dotSize = 5.dp,
                        activeWidth = 16.dp,
                        spacing = 5.dp,
                        modifier = Modifier.fillMaxWidth().height(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AllowanceSlideRow(budget: BudgetUi) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                budget.name,
                style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold),
                color = RupiKuColors.HeaderText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = RupiKuTokens.Space.Sm),
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(budget.dailyAllowance.toRupiah(), style = RupiKuText.Title18.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.HeaderText)
                Text(" /hari", style = RupiKuText.Small12, color = RupiKuColors.GlassText)
            }
        }
        BudgetProgressBar(
            (budget.percent / 100).toFloat(),
            budget.status.glassColor(),
            Modifier.padding(top = RupiKuTokens.Space.Sm),
            trackColor = RupiKuColors.GlassTrack,
        )
    }
}

private fun BudgetStatus.glassColor(): Color = when (this) {
    BudgetStatus.SAFE -> RupiKuColors.GlassSafe
    BudgetStatus.WARNING -> RupiKuColors.GlassWarning
    BudgetStatus.OVER -> RupiKuColors.GlassOver
}
