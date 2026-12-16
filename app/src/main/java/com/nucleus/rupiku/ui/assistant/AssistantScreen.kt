package com.nucleus.rupiku.ui.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.model.ChatMessageUi
import com.nucleus.rupiku.ui.model.ChatRole
import com.nucleus.rupiku.ui.model.SimulationLine
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val UserBubbleShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 4.dp, bottomStart = 18.dp)
private val AssistantBubbleShape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp)

/** Layar percakapan Tanya RupiKu bergaya messenger modern (papan AsistenF, AsistenKuotaF, AsistenOfflineF). */
@Composable
fun AssistantScreen(
    state: AssistantUiState,
    onEvent: (AssistantEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    HeaderSheetLayout(
        modifier = modifier,
        sheetColor = RupiKuColors.ChatCanvas,
        header = {
            TopBar(
                title = "Tanya RupiKu",
                onBack = { onEvent(AssistantEvent.Back) },
                actions = {
                    PillButton(
                        text = state.quotaLabel,
                        onClick = null,
                        height = RupiKuTokens.Size.PillSmall,
                    )
                },
            )
        },
    ) {
        if (state.isOffline) {
            NoticeBox(
                "Sedang offline. Jawaban dibuat tanpa AI.",
                modifier = Modifier.padding(start = RupiKuTokens.Space.Screen, end = RupiKuTokens.Space.Screen, top = RupiKuTokens.Space.Xxl),
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
            contentPadding = PaddingValues(
                start = RupiKuTokens.Space.Screen,
                end = RupiKuTokens.Space.Screen,
                top = if (state.isOffline) RupiKuTokens.Space.Sm else RupiKuTokens.Space.Xxl,
                bottom = RupiKuTokens.Space.Md,
            ),
        ) {
            itemsIndexed(state.messages, key = { _, it -> it.id }) { index, message ->
                Box(Modifier.fillMaxWidth().fadeUpReveal(index)) {
                    when (message.role) {
                        ChatRole.USER -> UserMessageBubble(message)
                        ChatRole.ASSISTANT -> AssistantMessageBubble(
                            message = message,
                            isOffline = state.isOffline,
                            onEvent = onEvent,
                        )
                    }
                }
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .background(RupiKuColors.White)
                .navigationBarsPadding()
                .consumeWindowInsets(WindowInsets.navigationBars)
                .imePadding(),
        ) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.Line))
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
            ) {
                if (state.quotaExhausted) {
                    QuotaExhaustedCard()
                } else {
                    AssistantInputBar(
                        input = state.input,
                        canSend = state.canSend,
                        onEvent = onEvent,
                    )
                }
            }
        }
    }
}

@Composable
private fun UserMessageBubble(message: ChatMessageUi) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier
                .widthIn(max = 304.dp)
                .shadow(
                    elevation = 4.dp,
                    shape = UserBubbleShape,
                    ambientColor = RupiKuColors.BlueLight.copy(alpha = 0.20f),
                    spotColor = RupiKuColors.BlueLight.copy(alpha = 0.22f),
                )
                .clip(UserBubbleShape)
                .background(RupiKuColors.BlueLight)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(message.text, style = RupiKuText.Body15, color = RupiKuColors.White)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(end = 2.dp),
        ) {
            if (message.timeLabel.isNotBlank()) {
                Text(message.timeLabel, style = RupiKuText.Small12, color = RupiKuColors.Placeholder)
            }
            Icon(
                Icons.Rounded.DoneAll,
                contentDescription = "Terkirim",
                tint = RupiKuColors.BlueLight,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun AssistantMessageBubble(
    message: ChatMessageUi,
    isOffline: Boolean,
    onEvent: (AssistantEvent) -> Unit,
) {
    val hasStructuredAdvice = message.simulation.isNotEmpty() || message.decision != null ||
        message.reasons != null || message.alternatives != null
    val metaFooter = buildString {
        if (message.timeLabel.isNotBlank()) append(message.timeLabel)
        if (hasStructuredAdvice) {
            if (isNotEmpty()) append(" · ")
            append(if (isOffline) "Mode offline" else "Angka dihitung RupiKu")
        }
    }

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(
            Modifier
                .widthIn(max = 332.dp)
                .shadow(
                    elevation = 4.dp,
                    shape = AssistantBubbleShape,
                    ambientColor = RupiKuColors.BlueDark.copy(alpha = 0.06f),
                    spotColor = RupiKuColors.BlueDark.copy(alpha = 0.08f),
                )
                .clip(AssistantBubbleShape)
                .background(RupiKuColors.White)
                .border(1.dp, RupiKuColors.BlueDark.copy(alpha = 0.05f), AssistantBubbleShape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (message.decision != null) {
                Text(
                    message.decision,
                    style = RupiKuText.Title16,
                    color = RupiKuColors.Ink,
                    modifier = Modifier.semantics { heading() },
                )
            }
            if (message.simulation.isNotEmpty()) {
                SimulationCard(message.simulation)
            }
            if (message.reasons != null) {
                BoldPrefixParagraph(prefix = "Alasan.", body = message.reasons)
            }
            if (message.alternatives != null) {
                BoldPrefixParagraph(prefix = "Alternatif.", body = message.alternatives)
            }
            if (message.text.isNotBlank()) {
                Text(message.text, style = RupiKuText.Body15, color = RupiKuColors.Ink)
            }
            if (hasStructuredAdvice) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
                ) {
                    PillButton(
                        text = "Catat pembelian",
                        onClick = { onEvent(AssistantEvent.RecordPurchaseClicked) },
                        height = RupiKuTokens.Size.PillSmall,
                        modifier = Modifier.border(1.dp, RupiKuColors.TileBorder, CircleShape),
                    )
                    PillButton(
                        text = "Pindah dana dulu",
                        onClick = { onEvent(AssistantEvent.TransferFirstClicked) },
                        height = RupiKuTokens.Size.PillSmall,
                        modifier = Modifier.border(1.dp, RupiKuColors.TileBorder, CircleShape),
                    )
                }
            }
        }
        if (metaFooter.isNotEmpty()) {
            Text(
                metaFooter,
                style = RupiKuText.Small12,
                color = RupiKuColors.Placeholder,
                modifier = Modifier.padding(start = 2.dp),
            )
        }
    }
}

@Composable
private fun SimulationCard(lines: List<SimulationLine>) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(RupiKuColors.ChatSimBg)
            .padding(RupiKuTokens.Space.Md),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            "SIMULASI RUPIKU",
            style = RupiKuText.Small12.copy(fontWeight = FontWeight.Bold),
            color = RupiKuColors.Secondary,
        )
        lines.forEach { line ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    line.label,
                    style = RupiKuText.Caption13,
                    color = RupiKuColors.Secondary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    line.value,
                    style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold),
                    color = RupiKuColors.Ink,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun BoldPrefixParagraph(prefix: String, body: String) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = RupiKuColors.Ink)) {
                append(prefix)
            }
            append(" ")
            append(body)
        },
        style = RupiKuText.Label14,
        color = RupiKuColors.Ink,
    )
}

@Composable
private fun QuotaExhaustedCard() {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Lg)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, RupiKuColors.Line, shape)
            .padding(RupiKuTokens.Space.Lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        IconCircle(Icons.Rounded.Schedule)
        Column {
            Text(
                "Kuota chat hari ini habis",
                style = RupiKuText.LabelStrong14,
                color = RupiKuColors.Ink,
            )
            Text(
                "Coba lagi besok.",
                style = RupiKuText.Caption13,
                color = RupiKuColors.Secondary,
            )
        }
    }
}

@Composable
private fun AssistantInputBar(
    input: String,
    canSend: Boolean,
    onEvent: (AssistantEvent) -> Unit,
) {
    val pillShape = RoundedCornerShape(28.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(pillShape)
            .background(RupiKuColors.ChatInputBg)
            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier
                .weight(1f)
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (input.isEmpty()) {
                Text(
                    "Tanya RupiKu...",
                    style = RupiKuText.Body15,
                    color = RupiKuColors.Placeholder,
                )
            }
            BasicTextField(
                value = input,
                onValueChange = { onEvent(AssistantEvent.InputChanged(it)) },
                maxLines = 3,
                textStyle = RupiKuText.Body15.copy(color = RupiKuColors.Ink),
                cursorBrush = SolidColor(RupiKuColors.BlueLight),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Inline Send button inside the input field
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (canSend) RupiKuColors.BlueLight else RupiKuColors.Disabled)
                .clickable(enabled = canSend, role = Role.Button, onClickLabel = "Kirim pesan") {
                    onEvent(AssistantEvent.SendClicked)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.ArrowUpward,
                contentDescription = "Kirim",
                tint = RupiKuColors.White,
                modifier = Modifier.size(18.dp),
            )
        }

        Box(
            Modifier
                .padding(horizontal = 4.dp)
                .width(1.dp)
                .height(20.dp)
                .background(RupiKuColors.ChatDivider),
        )

        ComposerActionIcon(
            icon = Icons.Rounded.PhotoCamera,
            contentDescription = "Kirim foto atau struk",
            onClick = { onEvent(AssistantEvent.CameraClicked) },
        )
        ComposerActionIcon(
            icon = Icons.Rounded.Mic,
            contentDescription = "Tanya dengan suara",
            onClick = { onEvent(AssistantEvent.VoiceClicked) },
        )
    }
}

@Composable
private fun ComposerActionIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = RupiKuColors.NavInactive,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun AssistantPreview() = RupiKuTheme {
    AssistantScreen(
        state = AssistantUiState(messages = SampleData.chat, quotaUsed = 17),
        onEvent = {},
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun AssistantQuotaExhaustedPreview() = RupiKuTheme {
    AssistantScreen(
        state = AssistantUiState(messages = SampleData.chat, quotaUsed = AssistantUiState.QUOTA_LIMIT),
        onEvent = {},
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun AssistantOfflinePreview() = RupiKuTheme {
    AssistantScreen(
        state = AssistantUiState(messages = SampleData.chat, quotaUsed = 17, isOffline = true),
        onEvent = {},
    )
}
