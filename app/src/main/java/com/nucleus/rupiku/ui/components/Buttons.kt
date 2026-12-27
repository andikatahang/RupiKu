package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

internal val ButtonHeight = 50.dp

/** Tombol ikon bulat. Area sentuh selalu minimal 44 dp walaupun lingkarannya 36. */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = RupiKuTokens.Size.IconButton,
    containerColor: Color = RupiKuColors.White,
    contentColor: Color = RupiKuColors.Ink,
    borderColor: Color = Color.Transparent,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(maxOf(size, RupiKuTokens.Size.MinTouch))
            .squishyPress(interactionSource, isCircle = true)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(size).clip(CircleShape).background(containerColor).border(1.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription, tint = contentColor, modifier = Modifier.size(if (size < 40.dp) 20.dp else 24.dp))
        }
    }
}

/** Status animasi tombol simpan morph: IDLE → LOADING (spinner) → SUCCESS (✓ hijau) atau ERROR (× merah + getar lalu balik). */
enum class SaveMorphStatus { IDLE, LOADING, SUCCESS, ERROR }

/** Tombol utama kapsul penuh (Full Pill System) untuk aksi utama semua layar & pop-up. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = RupiKuColors.Ink,
    trailingIcon: ImageVector? = null,
    /** Tampak mati (papan LoginF2Tolak) tetapi tetap bisa diketuk. */
    muted: Boolean = false,
    /** Jika true, tombol morph menjadi lingkaran loading lalu ceklis hijau (atau × merah jika gagal). */
    morphOnClick: Boolean = false,
    /** Status eksternal opsional dari ViewModel (Fase 4); null memakai alur otomatis Fase 1. */
    morphStatus: SaveMorphStatus? = null,
    /** Dipanggil setelah lingkaran error (× merah) selesai bergetar dan kembali ke bentuk tombol awal. */
    onMorphErrorSettled: () -> Unit = {},
    /** Hanya untuk [morphStatus] dari luar: dipanggil setelah centang sukses tampil. */
    onMorphSuccessSettled: () -> Unit = {},
) {
    if (morphOnClick || morphStatus != null) {
        MorphSavePrimaryButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            icon = icon,
            containerColor = containerColor,
            trailingIcon = trailingIcon,
            muted = muted,
            externalStatus = morphStatus,
            onErrorSettled = onMorphErrorSettled,
            onSuccessSettled = onMorphSuccessSettled,
        )
        return
    }
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(ButtonHeight)
            .squishyPress(interactionSource),
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CircleShape,
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (muted) RupiKuColors.Disabled else containerColor,
            contentColor = if (muted) RupiKuColors.Placeholder else RupiKuColors.White,
            disabledContainerColor = RupiKuColors.Disabled,
            disabledContentColor = RupiKuColors.Placeholder,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(RupiKuTokens.Space.Sm))
        }
        Text(text, style = RupiKuText.Button16)
        if (trailingIcon != null) {
            Spacer(Modifier.width(RupiKuTokens.Space.Sm))
            Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

/** Tombol sekunder kapsul penuh dengan border abu lembut. */
@Composable
fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = RupiKuColors.Disabled,
    leading: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(ButtonHeight)
            .squishyPress(interactionSource),
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CircleShape,
        border = BorderStroke(1.2.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = RupiKuColors.White, contentColor = RupiKuColors.Ink),
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(RupiKuTokens.Space.Sm))
        }
        Text(text, style = RupiKuText.Button16)
    }
}

/** Tombol aksi hapus/berisiko kapsul penuh (lembut tint merah atau merah solid untuk konfirmasi). */
@Composable
fun DangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    icon: ImageVector? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(ButtonHeight)
            .squishyPress(interactionSource),
        interactionSource = interactionSource,
        shape = CircleShape,
        border = if (filled) null else BorderStroke(1.dp, RupiKuColors.Error.copy(alpha = 0.14f)),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (filled) RupiKuColors.Error else RupiKuColors.ErrorTint,
            contentColor = if (filled) RupiKuColors.White else RupiKuColors.Error,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(RupiKuTokens.Space.Sm))
        }
        Text(text, style = RupiKuText.Button16)
    }
}

enum class PillStyle { Light, Glass }

/** Tombol aksi ringkas kapsul penuh: tonal abu lembut di panel putih atau kaca buram di header biru. */
@Composable
fun PillButton(
    text: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    style: PillStyle = PillStyle.Light,
    height: Dp = RupiKuTokens.Size.Pill,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val glass = style == PillStyle.Glass
    val content = if (glass) RupiKuColors.GlassButtonContent else RupiKuColors.Ink
    val backgroundColor = if (glass) RupiKuColors.GlassButton else RupiKuColors.Note
    val borderColor = if (glass) RupiKuColors.GlassButtonBorder else RupiKuColors.TileBorder
    // Area sentuh minimal MinTouch (44 dp); pil visual tetap [height] dan berada di tengah.
    Box(
        modifier
            .heightIn(min = RupiKuTokens.Size.MinTouch)
            .then(if (onClick != null) Modifier.squishyPress(interactionSource) else Modifier)
            .clip(CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .height(height)
                .clip(CircleShape)
                .background(backgroundColor)
                .border(1.dp, borderColor, CircleShape)
                .padding(horizontal = RupiKuTokens.Space.Lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            when {
                leading != null -> leading()
                icon != null -> Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            }
            Text(text, style = RupiKuText.LabelStrong14, color = content)
        }
    }
}
