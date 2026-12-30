package com.nucleus.rupiku.ui.more

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nucleus.rupiku.ui.assistant.AssetAccessSheet
import com.nucleus.rupiku.ui.assistant.accessLabel
import com.nucleus.rupiku.ui.components.DangerButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.ListRow
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.MessageSnackbar
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.ToggleRow
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.model.StreakUi
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.streak.StreakFlameAnimation
import com.nucleus.rupiku.ui.streak.StreakFlameTier
import com.nucleus.rupiku.ui.theme.AppThemeMode
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val MoreCardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/** Layar Lainnya: profil akun, navigasi fitur, pengaturan notifikasi, tampilan, ekspor/hapus data, dan keluar (papan LainnyaF, HapusDataF). */
@Composable
fun MoreScreen(
    state: MoreUiState,
    onEvent: (MoreEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    HeaderSheetLayout(
        modifier = modifier,
        header = { MoreHeader(state = state, onStreakClick = { onEvent(MoreEvent.StreakClicked) }) },
        sharedSheetKey = SharedTransitionKeys.WHITE_PANEL,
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
            MoreCardGroup(Modifier.fadeUpReveal(0)) {
                ListRow(
                    title = "Tanya RupiKu",
                    leading = { IconCircle(Icons.Rounded.Forum) },
                    trailing = { Chevron() },
                    onClick = { onEvent(MoreEvent.AssistantClicked) },
                )
                RowDivider()
                ListRow(
                    title = "Izin aset Tanya RupiKu",
                    subtitle = accessLabel(state.assets, state.allowedAssets),
                    leading = { IconCircle(Icons.Rounded.PrivacyTip) },
                    trailing = { Chevron() },
                    onClick = { onEvent(MoreEvent.AccessClicked) },
                )
                RowDivider()
                ListRow(
                    title = "Langganan",
                    leading = { IconCircle(Icons.Rounded.Autorenew) },
                    trailing = { Chevron() },
                    onClick = { onEvent(MoreEvent.SubscriptionClicked) },
                )
                RowDivider()
                ListRow(
                    title = "Kategori",
                    leading = { IconCircle(Icons.Rounded.Category) },
                    trailing = { Chevron() },
                    onClick = { onEvent(MoreEvent.CategoryClicked) },
                )
            }

            Text(
                "NOTIFIKASI",
                style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                color = RupiKuColors.Secondary,
                modifier = Modifier.padding(start = RupiKuTokens.Space.Xs).semantics { heading() },
            )

            MoreCardGroup(Modifier.fadeUpReveal(1)) {
                ToggleRow(
                    title = "Bajet hampir habis (80%)",
                    checked = state.notificationsAllowed && state.budgetNearAlert,
                    onCheckedChange = { onEvent(MoreEvent.BudgetNearToggled(it)) },
                )
                RowDivider()
                ToggleRow(
                    title = "Bajet terlampaui",
                    checked = state.notificationsAllowed && state.budgetOverAlert,
                    onCheckedChange = { onEvent(MoreEvent.BudgetOverToggled(it)) },
                )
                RowDivider()
                ToggleRow(
                    title = "Pengingat jaga streak, 19.00",
                    checked = state.notificationsAllowed && state.dailyReminder,
                    onCheckedChange = { onEvent(MoreEvent.ReminderToggled(it)) },
                )
            }

            Text(
                "TAMPILAN",
                style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp),
                color = RupiKuColors.Secondary,
                modifier = Modifier.padding(start = RupiKuTokens.Space.Xs).semantics { heading() },
            )

            MoreCardGroup(Modifier.fadeUpReveal(2)) {
                ThemeModeRow(
                    selected = state.themeMode,
                    onSelect = { onEvent(MoreEvent.ThemeModeSelected(it)) },
                )
            }

            MoreCardGroup(Modifier.fadeUpReveal(3)) {
                ListRow(
                    title = "Ekspor data",
                    leading = { IconCircle(Icons.Rounded.Download) },
                    trailing = { Chevron() },
                    onClick = { onEvent(MoreEvent.ExportClicked) },
                )
                RowDivider()
                DangerListRow(
                    title = "Hapus semua data",
                    onClick = { onEvent(MoreEvent.DeleteAllClicked) },
                )
            }

            OutlineButton(
                text = if (state.isGuest) "Masuk dengan Google" else "Keluar",
                onClick = { onEvent(if (state.isGuest) MoreEvent.SignInClicked else MoreEvent.LogoutClicked) },
                modifier = Modifier.fadeUpReveal(4),
                leading = {
                    Icon(
                        if (state.isGuest) Icons.AutoMirrored.Rounded.Login else Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
            )

            Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Size.BottomBarClearance))
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        MessageSnackbar(
            state.message,
            { onEvent(MoreEvent.MessageShown) },
            Modifier.padding(bottom = RupiKuTokens.Size.BottomBarClearance),
        )
    }

    state.accessDraft?.let { draft ->
        AssetAccessSheet(
            assets = state.assets,
            selected = draft,
            onChange = { onEvent(MoreEvent.AccessChanged(it)) },
            onSave = { onEvent(MoreEvent.AccessSaved) },
            onClose = { onEvent(MoreEvent.AccessClosed) },
        )
    }

    if (state.confirmDelete) {
        DeleteAllSheet(onEvent = onEvent)
    }

    if (state.confirmLogout) {
        LogoutConfirmSheet(email = state.user.email, onEvent = onEvent)
    }
}

@Composable
private fun MoreHeader(state: MoreUiState, onStreakClick: () -> Unit) {
    Text(
        "Lainnya",
        style = RupiKuText.Title24,
        color = RupiKuColors.HeaderText,
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(RupiKuTokens.Space.Xxxl))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
    ) {
        Box(
            Modifier
                .size(RupiKuTokens.Size.Avatar)
                .clip(CircleShape)
                .background(RupiKuColors.White)
                .border(1.dp, RupiKuColors.GlassBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(state.user.initial, style = RupiKuText.Title20, color = RupiKuColors.HeaderText)
        }
        Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs)) {
            Text(state.user.name, style = RupiKuText.Title16, color = RupiKuColors.HeaderText)
            Text(
                if (state.isGuest) "Tanpa akun · data hanya di HP ini" else "${state.user.email} · akun Google",
                style = RupiKuText.Caption13,
                color = RupiKuColors.GlassText,
            )
        }
    }
    if (state.streak.isLit) {
        Spacer(Modifier.height(RupiKuTokens.Space.Lg))
        MoreStreakStrip(streak = state.streak, onClick = onStreakClick)
    }
}

/**
 * Living Flame Glass Pill: strip apresiasi streak beranimasi di bawah profil akun.
 * Menekan card ini membuka halaman detail streak.
 */
@Composable
private fun MoreStreakStrip(streak: StreakUi, onClick: () -> Unit) {
    val tier = StreakFlameTier.fromDays(streak.days)
    val appreciationText = when {
        streak.inGraceDay -> "Hari toleransi aktif! Catat hari ini agar streak tetap menyala."
        streak.days > 30 -> "Hebat banget! Kebiasaan mencatatmu sudah jadi rutinitas."
        streak.days >= 8 -> "Luar biasa! Disiplin mencatat keuanganmu makin mantap."
        streak.days >= 3 -> "Konsisten mencatat! Teruskan kebiasaan baik ini ya."
        else -> "Awal yang bagus! Pertahankan kebiasaan mencatat setiap hari."
    }
    val stripShape = RoundedCornerShape(20.dp)
    val infinite = rememberInfiniteTransition(label = "streak_living_flame")

    val glowScale by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_scale",
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_alpha",
    )
    val shimmerPhase by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 2.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_phase",
    )

    val isDark = RupiKuColors.isDark
    val warmGlassBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                RupiKuColors.WhiteStatic.copy(alpha = 0.08f),
                tier.glowColor.copy(alpha = 0.18f),
            )
        } else {
            listOf(
                RupiKuColors.WhiteStatic.copy(alpha = 0.78f),
                tier.glowColor.copy(alpha = 0.16f),
            )
        },
    )

    Box(
        Modifier
            .fillMaxWidth()
            .clip(stripShape)
            .background(warmGlassBrush)
            .border(1.2.dp, RupiKuColors.WhiteStatic.copy(alpha = if (isDark) 0.16f else 0.92f), stripShape)
            .squishyClickable(onClick = onClick),
    ) {
        // Kilau shimmer cahaya lembut melintas periodik
        Canvas(Modifier.matchParentSize()) {
            if (shimmerPhase in -0.3f..1.35f) {
                val bandWidth = size.width * 0.28f
                val centerX = size.width * shimmerPhase
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            RupiKuColors.WhiteStatic.copy(alpha = if (isDark) 0.18f else 0.52f),
                            Color.Transparent,
                        ),
                        start = Offset(centerX - bandWidth, 0f),
                        end = Offset(centerX + bandWidth, size.height),
                    ),
                )
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = RupiKuTokens.Space.Md, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            // Medali api dengan aura bernapas & animasi api sesuai tier
            Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(46.dp)
                        .graphicsLayer {
                            scaleX = glowScale
                            scaleY = glowScale
                            alpha = glowAlpha
                        }
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tier.glowColor.copy(alpha = 0.75f),
                                    tier.outerBase.copy(alpha = 0.22f),
                                    Color.Transparent,
                                ),
                            ),
                            shape = CircleShape,
                        ),
                )
                Box(
                    Modifier
                        .size(38.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = CircleShape,
                            ambientColor = tier.glowColor.copy(alpha = 0.28f),
                            spotColor = tier.glowColor.copy(alpha = 0.28f),
                        )
                        .clip(CircleShape)
                        .background(RupiKuColors.White),
                    contentAlignment = Alignment.Center,
                ) {
                    StreakFlameAnimation(
                        tier = tier,
                        size = 30.dp,
                        isGrace = streak.inGraceDay,
                        showDecorations = false,
                        contentDescriptionText = "Streak ${streak.days} hari",
                    )
                }
            }

            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
                ) {
                    Text(
                        "Streak ${streak.days} hari",
                        style = RupiKuText.Title16.copy(fontWeight = FontWeight.ExtraBold),
                        color = RupiKuColors.Ink,
                    )
                    Text(
                        if (streak.inGraceDay) "Toleransi" else "Aktif",
                        style = RupiKuText.Micro10.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) tier.pillTextDark else tier.pillTextLight,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isDark) tier.pillBgDark else tier.pillBgLight)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(
                    appreciationText,
                    style = RupiKuText.Caption13,
                    color = RupiKuColors.AppreciationText,
                )
            }

            Chevron()
        }
    }
}

@Composable
private fun MoreCardGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(MoreCardShape)
            .border(1.dp, RupiKuColors.Line, MoreCardShape)
            .padding(horizontal = RupiKuTokens.Space.Lg),
        content = content,
    )
}

@Composable
private fun ThemeModeRow(selected: AppThemeMode, onSelect: (AppThemeMode) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = RupiKuTokens.Space.Md),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        Text(
            text = "Tema aplikasi",
            style = RupiKuText.Body15,
            color = RupiKuColors.Ink,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(RupiKuTokens.Radius.Md))
                .background(RupiKuColors.Segment)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AppThemeMode.entries.forEach { mode ->
                val active = mode == selected
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(RupiKuTokens.Radius.Sm))
                        .background(if (active) RupiKuColors.White else Color.Transparent)
                        .squishyClickable(onClick = { onSelect(mode) })
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = mode.label,
                        style = RupiKuText.Caption13.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (active) RupiKuColors.Ink else RupiKuColors.Secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DangerListRow(title: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = RupiKuTokens.Size.RowSingle)
            .squishyClickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        IconCircle(Icons.Rounded.Delete, contentColor = RupiKuColors.Error)
        Text(
            title,
            style = RupiKuText.Body15,
            color = RupiKuColors.Error,
            modifier = Modifier.weight(1f),
        )
        Chevron()
    }
}

@Composable
private fun Chevron() {
    Icon(
        Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = RupiKuColors.Secondary,
    )
}

@Composable
private fun RowDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
}

@Composable
private fun DeleteAllSheet(onEvent: (MoreEvent) -> Unit) {
    StepBottomSheet(
        title = "Hapus semua data?",
        titleLeading = {
            IconCircle(
                icon = Icons.Rounded.Delete,
                size = 32.dp,
                containerColor = RupiKuColors.ErrorTint,
                contentColor = RupiKuColors.Error,
            )
        },
        onClose = { onEvent(MoreEvent.DeleteDismissed) },
        secondary = {
            val dismissSheet = LocalSheetDismiss.current
            DangerButton(
                text = "Hapus semua data",
                onClick = { dismissSheet { onEvent(MoreEvent.DeleteConfirmed) } },
                filled = true,
            )
            OutlineButton(
                text = "Ekspor data dulu",
                onClick = { dismissSheet { onEvent(MoreEvent.ExportFirstClicked) } },
            )
        },
    ) {
        Text(
            "Semua catatan transaksi, aset, bajet, dan langganan di HP ini akan dihapus permanen dan tidak bisa dikembalikan.",
            style = RupiKuText.Body15,
            color = RupiKuColors.Secondary,
        )
    }
}

@Composable
private fun LogoutConfirmSheet(email: String, onEvent: (MoreEvent) -> Unit) {
    StepBottomSheet(
        title = "Keluar dari akun?",
        titleLeading = {
            IconCircle(
                icon = Icons.AutoMirrored.Rounded.Logout,
                size = 32.dp,
                containerColor = RupiKuColors.Note,
                contentColor = RupiKuColors.Ink,
            )
        },
        onClose = { onEvent(MoreEvent.LogoutDismissed) },
        secondary = {
            val dismissSheet = LocalSheetDismiss.current
            PrimaryButton(
                text = "Ya, keluar",
                onClick = { dismissSheet { onEvent(MoreEvent.LogoutConfirmed) } },
            )
            OutlineButton(
                text = "Batal",
                onClick = { dismissSheet { onEvent(MoreEvent.LogoutDismissed) } },
            )
        },
    ) {
        Text(
            "Kamu akan keluar dari $email. Kamu bisa masuk kembali kapan saja dengan akun Google yang sama.",
            style = RupiKuText.Body15,
            color = RupiKuColors.Secondary,
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun MoreScreenPreview() = RupiKuTheme {
    MoreScreen(MoreUiState(user = SampleData.user, streak = SampleData.streak), onEvent = {})
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun MoreDeleteDialogPreview() = RupiKuTheme {
    MoreScreen(MoreUiState(user = SampleData.user, streak = SampleData.streak, confirmDelete = true), onEvent = {})
}
