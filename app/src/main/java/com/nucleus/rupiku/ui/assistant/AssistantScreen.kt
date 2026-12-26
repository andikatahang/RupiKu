package com.nucleus.rupiku.ui.assistant

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.HeaderIconButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.MessageSnackbar
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.components.PillStyle
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.components.rupikuFieldContainer
import com.nucleus.rupiku.ui.model.ChatMessageUi
import com.nucleus.rupiku.ui.model.ChatRole
import com.nucleus.rupiku.ui.model.SimulationLine
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.PI
import kotlin.math.sin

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
    val itemCount = state.messages.size + if (state.isSending) 2 else 0
    // loadStatus ikut jadi kunci: daftar baru terpasang setelah kerangka muat hilang.
    LaunchedEffect(itemCount, state.loadStatus) {
        if (itemCount > 0) {
            listState.animateScrollToItem(itemCount - 1)
        }
    }

    state.accessDraft?.let { draft ->
        AssetAccessSheet(
            assets = state.assets,
            selected = draft,
            onChange = { onEvent(AssistantEvent.AccessChanged(it)) },
            onSave = { onEvent(AssistantEvent.AccessSaved) },
            onClose = { onEvent(AssistantEvent.AccessClosed) },
        )
    }

    if (state.sendFailed) {
        SendFailedSheet(onEvent)
    }

    HeaderSheetLayout(
        modifier = modifier,
        sheetColor = RupiKuColors.ChatCanvas,
        header = {
            TopBar(
                title = "Tanya RupiKu",
                onBack = { onEvent(AssistantEvent.Back) },
                actions = {
                    HeaderIconButton(
                        icon = Icons.Rounded.PrivacyTip,
                        contentDescription = "Izin baca aset",
                        onClick = { onEvent(AssistantEvent.AccessClicked) },
                    )
                    PillButton(
                        text = state.quotaLabel,
                        onClick = null,
                        style = PillStyle.Glass,
                        height = RupiKuTokens.Size.PillSmall,
                    )
                },
            )
        },
    ) {
        if (!state.isOnline) {
            NoticeBox(
                "Kamu sedang offline. Tanya RupiKu butuh internet.",
                modifier = Modifier.padding(start = RupiKuTokens.Space.Screen, end = RupiKuTokens.Space.Screen, top = RupiKuTokens.Space.Xxl),
            )
        }

        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            DataLoadContainer(
                status = state.loadStatus,
                onRetry = { onEvent(AssistantEvent.RetryClicked) },
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                    contentPadding = PaddingValues(
                        start = RupiKuTokens.Space.Screen,
                        end = RupiKuTokens.Space.Screen,
                        top = if (state.isOnline) RupiKuTokens.Space.Xxl else RupiKuTokens.Space.Sm,
                        bottom = RupiKuTokens.Space.Md,
                    ),
                ) {
                    if (itemCount == 0) {
                        item(key = "hint") {
                            Text(
                                "Tanya apa saja soal keuanganmu atau RupiKu, misalnya: Bulan ini paling boros di mana? " +
                                    "Atau: Aku pengen beli sepatu 800rb, oke ga?",
                                style = RupiKuText.Body15,
                                color = RupiKuColors.Secondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    itemsIndexed(state.messages, key = { _, it -> it.id }) { index, message ->
                        Box(Modifier.fillMaxWidth().fadeUpReveal(index)) {
                            when (message.role) {
                                ChatRole.USER -> UserMessageBubble(message)
                                ChatRole.ASSISTANT -> AssistantMessageBubble(message, onEvent)
                            }
                        }
                    }
                    state.pendingQuestion?.let { question ->
                        item(key = "pending") {
                            UserMessageBubble(ChatMessageUi(id = -2L, role = ChatRole.USER, text = question))
                        }
                        item(key = "sending") {
                            TypingBubble()
                        }
                    }
                }
            }
            // Di atas kolom ketik; inset navigasi sudah ditangani bilah di bawahnya.
            MessageSnackbar(
                message = state.message,
                onShown = { onEvent(AssistantEvent.MessageShown) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .consumeWindowInsets(WindowInsets.navigationBars),
            )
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
            Text(message.text, style = RupiKuText.Body15, color = RupiKuColors.WhiteStatic)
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
private fun Modifier.assistantBubble(): Modifier = this
    .shadow(
        elevation = 4.dp,
        shape = AssistantBubbleShape,
        ambientColor = RupiKuColors.BlueDark.copy(alpha = 0.06f),
        spotColor = RupiKuColors.BlueDark.copy(alpha = 0.08f),
    )
    .clip(AssistantBubbleShape)
    .background(RupiKuColors.White)
    .border(1.dp, RupiKuColors.BrandText.copy(alpha = 0.05f), AssistantBubbleShape)
    .padding(horizontal = 14.dp, vertical = 12.dp)

/** Tiga titik yang naik bergantian selama menunggu jawaban, seperti lawan bicara sedang mengetik. */
@Composable
private fun TypingBubble() {
    val phase by rememberInfiniteTransition(label = "typing").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1200, easing = LinearEasing)),
        label = "typing_phase",
    )
    Row(
        Modifier
            .assistantBubble()
            .height(20.dp)
            .semantics {
                contentDescription = "Tanya RupiKu sedang menyiapkan jawaban"
                liveRegion = LiveRegionMode.Polite
            },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            Box(
                Modifier
                    .size(8.dp)
                    .graphicsLayer {
                        val lift = sin((phase - index * 0.15f) * 2 * PI.toFloat()).coerceAtLeast(0f)
                        translationY = -4.dp.toPx() * lift
                        alpha = 0.4f + 0.6f * lift
                    }
                    .background(RupiKuColors.Secondary, CircleShape),
            )
        }
    }
}

@Composable
private fun AssistantMessageBubble(
    message: ChatMessageUi,
    onEvent: (AssistantEvent) -> Unit,
) {
    val hasStructuredAdvice = message.simulation.isNotEmpty() || message.decision != null ||
        message.reasons != null || message.alternatives != null
    val metaFooter = buildString {
        if (message.timeLabel.isNotBlank()) append(message.timeLabel)
        val note = when {
            message.isOffline -> "Mode offline"
            hasStructuredAdvice -> "Angka dihitung RupiKu"
            else -> null
        }
        if (note != null) {
            if (isNotEmpty()) append(" · ")
            append(note)
        }
    }

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(
            Modifier.widthIn(max = 332.dp).assistantBubble(),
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
            if (message.needsAccess) {
                PillButton(
                    text = "Atur izin aset",
                    onClick = { onEvent(AssistantEvent.AccessClicked) },
                    icon = Icons.Rounded.PrivacyTip,
                    height = RupiKuTokens.Size.PillSmall,
                )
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
                    )
                    PillButton(
                        text = "Pindah dana dulu",
                        onClick = { onEvent(AssistantEvent.TransferFirstClicked) },
                        height = RupiKuTokens.Size.PillSmall,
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
private fun SendFailedSheet(onEvent: (AssistantEvent) -> Unit) {
    StepBottomSheet(
        title = "Pesan gagal terkirim",
        onClose = { onEvent(AssistantEvent.SendFailureClosed) },
        primaryLabel = "Coba lagi",
        onPrimary = { onEvent(AssistantEvent.SendRetried) },
    ) {
        Text("Pertanyaanmu masih tersimpan.", style = RupiKuText.Body15, color = RupiKuColors.Secondary)
    }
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
    var focused by remember { mutableStateOf(false) }
    val pillShape = RoundedCornerShape(28.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .rupikuFieldContainer(focused = focused, isError = false, shape = pillShape)
            .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                cursorBrush = SolidColor(RupiKuColors.Ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused },
            )
        }

        // Inline Send button inside the input field
        val sendInteraction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .size(36.dp)
                .squishyPress(sendInteraction, isCircle = true)
                .clip(CircleShape)
                .background(if (canSend) RupiKuColors.BlueLight else RupiKuColors.Disabled)
                .clickable(
                    interactionSource = sendInteraction,
                    indication = null,
                    enabled = canSend,
                    role = Role.Button,
                    onClickLabel = "Kirim pesan",
                ) {
                    onEvent(AssistantEvent.SendClicked)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.ArrowUpward,
                contentDescription = "Kirim",
                tint = RupiKuColors.WhiteStatic,
                modifier = Modifier.size(18.dp),
            )
        }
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
        state = AssistantUiState(messages = SampleData.chat, quotaUsed = 17, isOnline = false),
        onEvent = {},
    )
}
