package com.nucleus.rupiku.ui.more

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.ui.components.DangerButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.ListRow
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.ToggleRow
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.model.StreakUi
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val MoreCardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/** Layar Lainnya: profil akun, navigasi fitur, pengaturan notifikasi, ekspor/hapus data, dan keluar (papan LainnyaF, HapusDataF). */
@Composable
fun MoreScreen(
    state: MoreUiState,
    onEvent: (MoreEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    HeaderSheetLayout(
        modifier = modifier,
        header = { MoreHeader(state) },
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
                    checked = state.budgetNearAlert,
                    onCheckedChange = { onEvent(MoreEvent.BudgetNearToggled(it)) },
                )
                RowDivider()
                ToggleRow(
                    title = "Bajet terlampaui",
                    checked = state.budgetOverAlert,
                    onCheckedChange = { onEvent(MoreEvent.BudgetOverToggled(it)) },
                )
                RowDivider()
                ToggleRow(
                    title = "Pengingat mencatat, 20.00",
                    checked = state.dailyReminder,
                    onCheckedChange = { onEvent(MoreEvent.ReminderToggled(it)) },
                )
            }

            MoreCardGroup(Modifier.fadeUpReveal(2)) {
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
                text = "Keluar",
                onClick = { onEvent(MoreEvent.LogoutClicked) },
                modifier = Modifier.fadeUpReveal(3),
                leading = {
                    Icon(
                        Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
            )

            Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Size.BottomBarClearance))
        }
    }

    if (state.confirmDelete) {
        DeleteAllSheet(onEvent = onEvent)
    }

    if (state.confirmLogout) {
        LogoutConfirmSheet(email = state.user.email, onEvent = onEvent)
    }
}

@Composable
private fun MoreHeader(state: MoreUiState) {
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
                "${state.user.email} · akun Google",
                style = RupiKuText.Caption13,
                color = RupiKuColors.GlassText,
            )
        }
    }
    Spacer(Modifier.height(RupiKuTokens.Space.Lg))
    MoreStreakStrip(streak = state.streak)
}

/** Strip kaca buram streak mencatat di bawah profil akun (Opsi 3), selaras gaya kartu Jatah Harian Beranda. */
@Composable
private fun MoreStreakStrip(streak: StreakUi) {
    val nextMilestone = StreakUi.MILESTONES.firstOrNull { it > streak.days } ?: StreakUi.MILESTONES.last()
    val progress = (streak.days.toFloat() / nextMilestone.toFloat()).coerceIn(0f, 1f)
    val targetLabel = if (streak.days >= StreakUi.MILESTONES.last()) {
        "Target tercapai"
    } else {
        "${streak.days}/$nextMilestone hari"
    }
    val stripShape = RoundedCornerShape(18.dp)

    Row(
        Modifier
            .fillMaxWidth()
            .clip(stripShape)
            .background(Color.White.copy(alpha = 0.42f))
            .border(1.dp, Color.White.copy(alpha = 0.75f), stripShape)
            .padding(horizontal = RupiKuTokens.Space.Md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_streak),
                contentDescription = "Streak ${streak.days} hari",
                modifier = Modifier.size(22.dp),
            )
        }
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Streak ${streak.days} hari",
                    style = RupiKuText.LabelStrong14,
                    color = RupiKuColors.HeaderText,
                )
                Text(
                    targetLabel,
                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                    color = RupiKuColors.Warning,
                )
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(RupiKuColors.GlassTrack),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(RupiKuColors.Yellow, Color(0xFFF27D16)),
                            ),
                        ),
                )
            }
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
