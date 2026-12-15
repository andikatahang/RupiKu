package com.nucleus.rupiku.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Ikon garis dari papan NavF (bukan ikon terisi Material). Berat garis berubah saat aktif. */
enum class BottomTab(val pattern: String, val route: String, val label: String, val pathData: String) {
    HOME(Routes.HOME, Routes.HOME, "Beranda", "M4 10.5 12 4l8 6.5V20h-5v-6h-6v6H4z"),
    ACTIVITY(Routes.ACTIVITY, Routes.activity(), "Aktivitas", "M5 4h14v16H5zM8 9h8M8 13h8M8 17h5"),
    BUDGET(Routes.BUDGET, Routes.BUDGET, "Budget", "M6 3h12v18H6zM9 7h6M9 12h.01M12 12h.01M15 12h.01M9 16h.01M12 16h.01M15 16h.01"),
    MORE(Routes.MORE, Routes.MORE, "Lainnya", "M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z"),
}

fun NavController.navigateToTab(tab: BottomTab) {
    if (currentDestination?.route == tab.pattern) return
    if (tab == BottomTab.HOME && popBackStack(Routes.HOME, inclusive = false, saveState = true)) return
    navigate(tab.route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun RupiKuBottomBar(
    current: BottomTab,
    onSelect: (BottomTab) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val barShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
    Box(
        modifier
            .navigationBarsPadding()
            .padding(start = RupiKuTokens.Space.Lg, end = RupiKuTokens.Space.Lg, bottom = RupiKuTokens.Space.Xxl)
            .fillMaxWidth()
            .height(RupiKuTokens.Size.NavBar),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(RupiKuTokens.Size.NavBar)
                .shadow(24.dp, barShape, ambientColor = Color.Black.copy(alpha = 0.18f), spotColor = Color.Black.copy(alpha = 0.18f))
                .clip(barShape)
                .background(RupiKuColors.NavBar)
                .border(1.dp, Color.White.copy(alpha = 0.6f), barShape)
                .padding(horizontal = RupiKuTokens.Space.Sm)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomTab.entries.forEachIndexed { index, tab ->
                if (index == 2) Spacer(Modifier.width(RupiKuTokens.Size.Fab))
                TabItem(tab, selected = tab == current) { onSelect(tab) }
            }
        }
        Box(
            Modifier
                .offset(y = (-14).dp)
                .size(RupiKuTokens.Size.Fab)
                .shadow(16.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.25f))
                .clip(CircleShape)
                .background(RupiKuColors.Ink)
                .clickable(role = Role.Button, onClickLabel = "Catat transaksi", onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                boardIcon("Tambah", "M12 5v14M5 12h14", strokeWidth = 2f),
                contentDescription = "Catat transaksi",
                tint = RupiKuColors.White,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

@Composable
private fun TabItem(tab: BottomTab, selected: Boolean, onClick: () -> Unit) {
    val color = if (selected) RupiKuColors.Ink else RupiKuColors.NavInactive
    val icon = remember(tab, selected) {
        boardIcon(tab.label, tab.pathData, strokeWidth = if (selected) ACTIVE_STROKE else INACTIVE_STROKE)
    }
    Column(
        Modifier
            .width(60.dp)
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Md))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        Text(
            tab.label,
            style = RupiKuText.Small12.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = color,
        )
    }
}

private const val ACTIVE_STROKE = 2.2f
private const val INACTIVE_STROKE = 1.6f

/** Ikon 24dp bergaya garis: tint Icon menimpa warna goresan, jadi warna di sini tidak dipakai. */
private fun boardIcon(name: String, pathData: String, strokeWidth: Float): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .addPath(
            pathData = addPathNodes(pathData),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
        .build()
