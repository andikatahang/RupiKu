package com.nucleus.rupiku.ui.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.components.CircleIconButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.components.RupiKuTextField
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

/** Layar percakapan Tanya RupiKu (papan AsistenF, AsistenKuotaF, AsistenOfflineF). */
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
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
            contentPadding = PaddingValues(
                start = RupiKuTokens.Space.Screen,
                end = RupiKuTokens.Space.Screen,
                top = if (state.isOffline) RupiKuTokens.Space.Sm else RupiKuTokens.Space.Xxl,
                bottom = RupiKuTokens.Space.Sm,
            ),
        ) {
            itemsIndexed(state.messages, key = { _, it -> it.id }) { index, message ->
                Box(Modifier.fillMaxWidth().fadeUpReveal(index)) {
                    when (message.role) {
                        ChatRole.USER -> UserMessageBubble(message.text)
                        ChatRole.ASSISTANT -> AssistantMessageContent(
                            message = message,
                            isOffline = state.isOffline,
                            onEvent = onEvent,
                        )
                    }
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .consumeWindowInsets(WindowInsets.navigationBars)
                .imePadding()
                .padding(start = RupiKuTokens.Space.Screen, end = RupiKuTokens.Space.Screen, bottom = RupiKuTokens.Space.Lg),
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

@Composable
private fun UserMessageBubble(text: String) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Lg)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Box(
            Modifier
                .widthIn(max = 312.dp)
                .clip(shape)
                .background(RupiKuColors.Ink)
                .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
        ) {
            Text(text, style = RupiKuText.Body15, color = RupiKuColors.White)
        }
    }
}

@Composable
private fun AssistantMessageContent(
    message: ChatMessageUi,
    isOffline: Boolean,
    onEvent: (AssistantEvent) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        if (message.simulation.isNotEmpty()) {
            SimulationCard(message.simulation)
        }
        if (message.decision != null) {
            Text(
                message.decision,
                style = RupiKuText.Title18,
                color = RupiKuColors.Ink,
                modifier = Modifier.semantics { heading() },
            )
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
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            PillButton(
                text = "Catat pembelian",
                onClick = { onEvent(AssistantEvent.RecordPurchaseClicked) },
                modifier = Modifier.border(1.dp, RupiKuColors.Line, CircleShape),
            )
            PillButton(
                text = "Pindah dana dulu",
                onClick = { onEvent(AssistantEvent.TransferFirstClicked) },
                modifier = Modifier.border(1.dp, RupiKuColors.Line, CircleShape),
            )
        }
        Text(
            if (isOffline) "Mode offline" else "Angka dihitung oleh RupiKu.",
            style = RupiKuText.Small12,
            color = RupiKuColors.Secondary,
        )
    }
}

@Composable
private fun SimulationCard(lines: List<SimulationLine>) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Lg)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(RupiKuColors.Note)
            .padding(RupiKuTokens.Space.Lg),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        Text(
            "SIMULASI RUPIKU",
            style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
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
        style = RupiKuText.Body15,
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
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        RupiKuTextField(
            value = input,
            onValueChange = { onEvent(AssistantEvent.InputChanged(it)) },
            placeholder = "Tanya soal rencana belanja…",
            modifier = Modifier.weight(1f),
        )
        CircleIconButton(
            icon = Icons.Rounded.ArrowUpward,
            contentDescription = "Kirim",
            onClick = { onEvent(AssistantEvent.SendClicked) },
            enabled = canSend,
            containerColor = if (canSend) RupiKuColors.Ink else RupiKuColors.Disabled,
            contentColor = RupiKuColors.White,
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
