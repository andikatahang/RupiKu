package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.nucleus.rupiku.R
import com.nucleus.rupiku.ui.theme.RupiKuColors

/** Latar seluruh layar memakai gambar Background - Light.png atau Background - Dark.png di atas warna dasar Canvas. */
@Composable
fun RupiKuBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(RupiKuColors.Canvas)) {
        Image(
            painter = painterResource(if (RupiKuColors.isDark) R.drawable.background_dark else R.drawable.background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.matchParentSize(),
        )
        content()
    }
}
