package com.nucleus.rupiku.ui.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object RupiKuTokens {
    object Radius {
        val Sm = 8.dp
        val Md = 12.dp
        val Lg = 16.dp
        val Xl = 24.dp
        val Sheet = 32.dp
    }

    object Space {
        val Xs = 4.dp
        val Sm = 8.dp
        val Md = 12.dp
        val Lg = 16.dp
        val Screen = 20.dp
        val Xxl = 24.dp
        val Xxxl = 32.dp
    }

    object Size {
        val Control = 52.dp
        val IconButton = 44.dp
        val CloseButton = 36.dp
        val Pill = 44.dp
        val PillSmall = 36.dp
        val ListIcon = 40.dp
        val ListIconLarge = 48.dp
        val Avatar = 48.dp
        val ToggleWidth = 48.dp
        val ToggleHeight = 28.dp
        val Checkbox = 24.dp
        val Progress = 8.dp
        val RowSingle = 52.dp
        val RowDouble = 60.dp
        val NavBar = 72.dp
        val Fab = 56.dp
        val MinTouch = 44.dp

        /** Ruang kosong di bawah konten layar tab supaya tidak tertutup navigasi bawah. */
        val BottomBarClearance = 108.dp
    }

    /** Ukuran khusus layar login (papan LoginF). */
    object Login {
        val HeaderTop = 100.dp
        val CardStackWidth = 280.dp
        val CardStackHeight = 200.dp
        val CardHeight = 120.dp
        val FrontCardHeight = 128.dp
        val GoogleBadge = 28.dp
        val ConsentAvatar = 40.dp
        val SheetBottom = 40.dp
        val TitleGap = 40.dp
        val BodyMaxWidth = 300.dp
        val BackCardInset = 28.dp
        val FrontCardOffsetY = 72.dp
        val BodyLineHeight = 22.5.sp
        val GoogleLetter = 16.sp
    }

    /** Ukuran khusus Beranda (papan BerandaFigma). */
    object Home {
        val CardOverlap = 24.dp
        val CardShadow = 6.dp
        val RingSize = 168.dp
        val RingStroke = 14.dp
        val RingOffset = 72.dp
        val DashOn = 6.dp
        val DashOff = 4.dp
        val AddIcon = 24.dp
        const val SubtitleAlphaFront = 0.7f
        const val SubtitleAlphaBack = 0.8f
        const val PocketNameAlpha = 0.7f
        const val BodyLineHeight = 1.5f
    }

    /** Ukuran khusus Tambah aset, Detail aset, dan Atur kantong (papan TambahAsetF, AsetKantongF, DetailAsetF). */
    object Asset {
        const val ProviderColumns = 3
        val ProviderGap = 8.dp
        val PocketAmountWidth = 152.dp
        val TitleIcon = 24.dp
        val StatusIcon = 20.dp
    }
}
