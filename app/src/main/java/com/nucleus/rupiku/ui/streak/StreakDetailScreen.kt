package com.nucleus.rupiku.ui.streak

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nucleus.rupiku.domain.StreakCalculator
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.model.StreakDayState
import com.nucleus.rupiku.ui.model.StreakDayUi
import com.nucleus.rupiku.ui.model.StreakUi
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val DetailCardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/**
 * Layar detail streak mencatat: menampilkan animasi api sesuai tier (1–7 Kuning, 8–30 Orange, 30++ Ungu),
 * status hari toleransi, aktivitas 7 hari terakhir, progres tingkatan api, rekor terbaik, dan aturan streak.
 */
@Composable
fun StreakDetailScreen(
    streak: StreakUi,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tier = StreakFlameTier.fromDays(streak.days)
    val isDark = RupiKuColors.isDark
    val recentDays = streak.recentDays.ifEmpty { defaultRecentDays(streak) }

    HeaderSheetLayout(
        modifier = modifier,
        headerBottomSpacing = RupiKuTokens.Space.Lg,
        sharedSheetKey = SharedTransitionKeys.WHITE_PANEL,
        header = {
            TopBar(title = "Streak Mencatat", onBack = onBack)
            Spacer(Modifier.height(RupiKuTokens.Space.Sm))
            StreakHeroHeader(streak = streak, tier = tier, isDark = isDark)
        },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = RupiKuTokens.Space.Screen,
                    end = RupiKuTokens.Space.Screen,
                    top = RupiKuTokens.Space.Xxl,
                ),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
        ) {
            if (streak.inGraceDay) {
                GraceDayBanner(days = streak.days, isDark = isDark, modifier = Modifier.fadeUpReveal(0))
            }

            WeeklyActivityCard(
                days = recentDays,
                tier = tier,
                inGraceDay = streak.inGraceDay,
                recordedToday = streak.recordedToday,
                isDark = isDark,
                modifier = Modifier.fadeUpReveal(1),
            )

            FlameTierProgressCard(
                currentDays = streak.days,
                activeTier = tier,
                isDark = isDark,
                modifier = Modifier.fadeUpReveal(2),
            )

            BestRecordRow(
                bestDays = maxOf(streak.bestDays, streak.days),
                tier = tier,
                isDark = isDark,
                modifier = Modifier.fadeUpReveal(3),
            )

            BadgeRow(streak.earned, tier, isDark, Modifier.fadeUpReveal(4))

            StreakRulesCard(modifier = Modifier.fadeUpReveal(5))

            Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Space.Xxl))
        }
    }
}

@Composable
private fun StreakHeroHeader(
    streak: StreakUi,
    tier: StreakFlameTier,
    isDark: Boolean,
) {
    val pillBg = if (isDark) tier.pillBgDark else tier.pillBgLight
    val pillText = if (isDark) tier.pillTextDark else tier.pillTextLight
    val accent = if (isDark) tier.accentDark else tier.accentLight

    val badgeLabel = if (streak.inGraceDay) {
        "Toleransi 1 Hari · Selamatkan!"
    } else {
        "${tier.label} · ${tier.rangeLabel}"
    }

    val message = when {
        streak.inGraceDay -> "Catat 1 transaksi hari ini agar streak ${streak.days} harimu tetap menyala."
        streak.days > 30 -> "Hebat banget! Kebiasaan mencatatmu sudah jadi rutinitas."
        streak.days >= 8 -> "Luar biasa! Disiplin mencatat keuanganmu makin mantap."
        streak.days >= 3 -> "Konsisten mencatat! Teruskan kebiasaan baik ini ya."
        else -> "Awal yang bagus! Pertahankan kebiasaan mencatat setiap hari."
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StreakFlameAnimation(
            tier = tier,
            size = 140.dp,
            isGrace = streak.inGraceDay,
            contentDescriptionText = "Animasi ${tier.label} untuk streak ${streak.days} hari",
        )

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "${streak.days}",
                style = RupiKuText.Display36.copy(fontSize = 42.sp, fontWeight = FontWeight.ExtraBold),
                color = RupiKuColors.HeaderText,
            )
            Text(
                text = "Hari",
                style = RupiKuText.Title16.copy(fontWeight = FontWeight.Bold),
                color = RupiKuColors.GlassText,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }

        Spacer(Modifier.height(RupiKuTokens.Space.Sm))

        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(pillBg)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = badgeLabel,
                style = RupiKuText.Small12.copy(fontWeight = FontWeight.Bold),
                color = pillText,
            )
        }

        Spacer(Modifier.height(RupiKuTokens.Space.Sm))

        Text(
            text = message,
            style = RupiKuText.Caption13,
            color = RupiKuColors.GlassText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = RupiKuTokens.Space.Lg),
        )
    }
}

@Composable
private fun GraceDayBanner(days: Int, isDark: Boolean, modifier: Modifier = Modifier) {
    val bg = RupiKuColors.Yellow.copy(alpha = if (isDark) 0.16f else 0.18f)
    val border = RupiKuColors.Yellow.copy(alpha = 0.55f)
    val titleColor = if (isDark) RupiKuColors.Yellow else RupiKuColors.Warning

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .padding(RupiKuTokens.Space.Md),
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Rounded.HourglassTop,
            contentDescription = null,
            tint = titleColor,
            modifier = Modifier.size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Hari Toleransi Aktif",
                style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Bold),
                color = titleColor,
            )
            Text(
                text = "Kemarin terlewat 1 hari. Catat 1 transaksi hari ini untuk melanjutkan streak $days harimu!",
                style = RupiKuText.Small12,
                color = RupiKuColors.Secondary,
            )
        }
    }
}

@Composable
private fun WeeklyActivityCard(
    days: List<StreakDayUi>,
    tier: StreakFlameTier,
    inGraceDay: Boolean,
    recordedToday: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val badgeBg = when {
        inGraceDay || !recordedToday -> RupiKuColors.Yellow.copy(alpha = if (isDark) 0.20f else 0.24f)
        else -> RupiKuColors.SafeTint
    }
    val badgeFg = when {
        inGraceDay || !recordedToday -> if (isDark) RupiKuColors.Yellow else RupiKuColors.Warning
        else -> RupiKuColors.Safe
    }
    val badgeText = if (recordedToday && !inGraceDay) "Hari ini tercatat" else "Belum tercatat hari ini"
    val accent = if (isDark) tier.accentDark else tier.accentLight

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(DetailCardShape)
            .border(1.dp, RupiKuColors.Line, DetailCardShape)
            .padding(RupiKuTokens.Space.Lg),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "7 Hari Terakhir",
                style = RupiKuText.Title16.copy(fontSize = 14.sp),
                color = RupiKuColors.Ink,
            )
            Text(
                text = badgeText,
                style = RupiKuText.Small12.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = badgeFg,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            days.forEach { item ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val isLit = item.state == StreakDayState.LIT || item.state == StreakDayState.TODAY
                    val isToday = item.state == StreakDayState.TODAY
                    val isMissed = item.state == StreakDayState.MISSED_GRACE
                    val isGracePending = item.state == StreakDayState.GRACE_PENDING

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .let { m ->
                                if (isToday) {
                                    m.border(2.dp, accent, CircleShape).padding(3.dp)
                                } else {
                                    m
                                }
                            }
                            .clip(CircleShape)
                            .let { m ->
                                when {
                                    isLit -> m.background(
                                        Brush.linearGradient(listOf(tier.barStart, tier.barEnd)),
                                    )
                                    isMissed -> m
                                        .background(RupiKuColors.Yellow.copy(alpha = 0.20f))
                                        .border(1.5.dp, RupiKuColors.Warning, CircleShape)
                                    isGracePending -> m.border(2.dp, RupiKuColors.Warning, CircleShape)
                                    else -> m.background(RupiKuColors.IconBg)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            isLit -> Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            isMissed -> Text(
                                "1h",
                                style = RupiKuText.Small12.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = if (isDark) RupiKuColors.Yellow else RupiKuColors.Warning,
                            )
                            isGracePending -> Icon(
                                Icons.Rounded.PriorityHigh,
                                contentDescription = null,
                                tint = if (isDark) RupiKuColors.Yellow else RupiKuColors.Warning,
                                modifier = Modifier.size(16.dp),
                            )
                            else -> Box(
                                Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(RupiKuColors.Placeholder),
                            )
                        }
                    }

                    Text(
                        text = item.label,
                        style = RupiKuText.Small12.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isToday || isGracePending) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isToday || isGracePending) RupiKuColors.Ink else RupiKuColors.Secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun FlameTierProgressCard(
    currentDays: Int,
    activeTier: StreakFlameTier,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val nextLabel = when (activeTier) {
        StreakFlameTier.YELLOW -> "${(8 - currentDays).coerceAtLeast(1)} hari lagi ke Orange"
        StreakFlameTier.ORANGE -> "${(31 - currentDays).coerceAtLeast(1)} hari lagi ke Ungu"
        StreakFlameTier.PURPLE -> "Tier tertinggi tercapai"
    }
    val progress = when (activeTier) {
        StreakFlameTier.YELLOW -> (currentDays / 7f).coerceIn(0.12f, 1f)
        StreakFlameTier.ORANGE -> ((currentDays - 7) / 23f).coerceIn(0.08f, 1f)
        StreakFlameTier.PURPLE -> 1f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(DetailCardShape)
            .border(1.dp, RupiKuColors.Line, DetailCardShape)
            .padding(RupiKuTokens.Space.Lg),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Tingkatan Api",
                style = RupiKuText.Title16.copy(fontSize = 14.sp),
                color = RupiKuColors.Ink,
            )
            Text(
                text = nextLabel,
                style = RupiKuText.Small12.copy(fontWeight = FontWeight.Medium),
                color = RupiKuColors.Secondary,
            )
        }

        // Progress bar
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(RupiKuColors.Segment),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(activeTier.barStart, activeTier.barEnd))),
            )
        }

        // 3 Tier cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            StreakFlameTier.entries.forEach { tier ->
                val isSelected = tier == activeTier
                val borderCol = if (isSelected) {
                    if (isDark) tier.accentDark else tier.accentLight
                } else {
                    RupiKuColors.Line
                }
                val bgCol = if (isSelected) {
                    if (isDark) tier.pillBgDark else tier.pillBgLight
                } else {
                    RupiKuColors.EmptyCard
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
                        .background(bgCol)
                        .border(if (isSelected) 1.5.dp else 1.dp, borderCol, RoundedCornerShape(RupiKuTokens.Radius.Lg))
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(tier.barStart, tier.barEnd))),
                    )
                    Text(
                        text = tier.label.removePrefix("Api "),
                        style = RupiKuText.Small12.copy(fontWeight = FontWeight.Bold),
                        color = RupiKuColors.Ink,
                    )
                    Text(
                        text = tier.shortRange,
                        style = RupiKuText.Small12.copy(fontSize = 11.sp),
                        color = RupiKuColors.Secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun BestRecordRow(
    bestDays: Int,
    tier: StreakFlameTier,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = if (isDark) tier.accentDark else tier.accentLight
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .border(1.dp, RupiKuColors.Line, RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isDark) tier.pillBgDark else tier.pillBgLight),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = "Rekor Terbaik",
                style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold),
                color = RupiKuColors.Ink,
            )
        }
        Text(
            text = "$bestDays hari",
            style = RupiKuText.Title16.copy(fontWeight = FontWeight.ExtraBold),
            color = RupiKuColors.Ink,
        )
    }
}

@Composable
private fun BadgeRow(earned: Set<Int>, tier: StreakFlameTier, isDark: Boolean, modifier: Modifier = Modifier) {
    val accent = if (isDark) tier.accentDark else tier.accentLight
    val earnedBg = if (isDark) tier.pillBgDark else tier.pillBgLight
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .border(1.dp, RupiKuColors.Line, RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        StreakCalculator.MILESTONES.forEach { days ->
            val isEarned = days in earned
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.semantics(mergeDescendants = true) {
                    stateDescription = if (isEarned) "Badge sudah didapat" else "Badge belum didapat"
                },
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isEarned) earnedBg else RupiKuColors.Note),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isEarned) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = if (isEarned) accent else RupiKuColors.Secondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    "$days hari",
                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isEarned) RupiKuColors.Ink else RupiKuColors.Secondary,
                )
            }
        }
    }
}

@Composable
private fun StreakRulesCard(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .background(RupiKuColors.Note)
            .padding(RupiKuTokens.Space.Lg),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "Cara menjaga streak",
            style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Bold),
            color = RupiKuColors.Ink,
        )
        Text(
            text = "• Api menyala mulai hari ke-2 mencatat transaksi berturut-turut.",
            style = RupiKuText.Small12,
            color = RupiKuColors.Secondary,
        )
        Text(
            text = "• Toleransi 1 hari: jika terlewat 1 hari penuh, mencatat keesokan harinya tetap melanjutkan streak.",
            style = RupiKuText.Small12,
            color = RupiKuColors.Secondary,
        )
    }
}

private fun defaultRecentDays(streak: StreakUi): List<StreakDayUi> {
    val labels = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val litCount = streak.days.coerceIn(0, 6)
    return labels.mapIndexed { idx, label ->
        val state = when {
            idx == 6 -> StreakDayState.FUTURE
            streak.inGraceDay && idx == 5 -> StreakDayState.GRACE_PENDING
            streak.inGraceDay && idx == 4 -> StreakDayState.MISSED_GRACE
            idx == 5 && streak.recordedToday -> StreakDayState.TODAY
            idx >= (6 - litCount) -> StreakDayState.LIT
            else -> StreakDayState.OFF
        }
        StreakDayUi(label = label, state = state)
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun StreakDetailYellowPreview() = RupiKuTheme {
    StreakDetailScreen(streak = SampleData.streak, onBack = {})
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun StreakDetailOrangePreview() = RupiKuTheme {
    StreakDetailScreen(streak = StreakUi(days = 14, bestDays = 21), onBack = {})
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun StreakDetailPurplePreview() = RupiKuTheme {
    StreakDetailScreen(streak = StreakUi(days = 42, bestDays = 42), onBack = {})
}
