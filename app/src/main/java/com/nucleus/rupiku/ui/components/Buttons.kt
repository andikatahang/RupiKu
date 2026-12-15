package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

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
) {
    Box(
        modifier
            .size(maxOf(size, RupiKuTokens.Size.MinTouch))
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(size).clip(CircleShape).background(containerColor), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription, tint = contentColor, modifier = Modifier.size(if (size < 40.dp) 20.dp else 24.dp))
        }
    }
}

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
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(RupiKuTokens.Size.Control),
        enabled = enabled,
        shape = RoundedCornerShape(RupiKuTokens.Radius.Md),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (muted) RupiKuColors.Disabled else containerColor,
            contentColor = if (muted) RupiKuColors.Placeholder else RupiKuColors.White,
            disabledContainerColor = RupiKuColors.Disabled,
            disabledContentColor = RupiKuColors.Placeholder,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(RupiKuTokens.Space.Md))
        }
        Text(text, style = RupiKuText.Button16)
        if (trailingIcon != null) {
            Spacer(Modifier.width(RupiKuTokens.Space.Md))
            Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = RupiKuColors.Ink,
    leading: (@Composable () -> Unit)? = null,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(RupiKuTokens.Size.Control),
        enabled = enabled,
        shape = RoundedCornerShape(RupiKuTokens.Radius.Md),
        border = BorderStroke(1.5.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = RupiKuColors.White, contentColor = RupiKuColors.Ink),
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(RupiKuTokens.Space.Md))
        }
        Text(text, style = RupiKuText.Button16)
    }
}

enum class PillStyle { Light, Glass }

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
    val glass = style == PillStyle.Glass
    val content = if (glass) RupiKuColors.HeaderText else RupiKuColors.Ink
    // Area sentuh minimal MinTouch (44 dp); pil visual tetap [height] dan berada di tengah.
    Box(
        modifier
            .heightIn(min = RupiKuTokens.Size.MinTouch)
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .height(height)
                .clip(CircleShape)
                .background(if (glass) RupiKuColors.GlassFill else RupiKuColors.White)
                .then(if (glass) Modifier.border(1.dp, RupiKuColors.GlassBorder, CircleShape) else Modifier)
                .padding(horizontal = RupiKuTokens.Space.Lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            when {
                leading != null -> leading()
                icon != null -> Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            }
            Text(text, style = RupiKuText.LabelStrong14, color = content)
        }
    }
}
