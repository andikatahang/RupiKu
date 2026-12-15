package com.nucleus.rupiku.ui.login

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.ui.components.CheckRow
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.RupiKuBackground
import com.nucleus.rupiku.ui.components.StepIndicator
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Papan LoginF/LoginF2: lembar putih menempel di bawah dan setinggi isinya, bukan mengisi sisa layar. */
@Composable
fun LoginScreen(state: LoginUiState, onEvent: (LoginEvent) -> Unit, modifier: Modifier = Modifier) {
    RupiKuBackground(modifier) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .statusBarsPadding()
                    .padding(top = RupiKuTokens.Login.HeaderTop, start = RupiKuTokens.Space.Screen, end = RupiKuTokens.Space.Screen)
                    .weight(1f),
            ) {
                when (state.step) {
                    LoginStep.SIGN_IN -> SignInHeader()
                    LoginStep.CONSENT -> ConsentHeader(state)
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = RupiKuTokens.Radius.Sheet, topEnd = RupiKuTokens.Radius.Sheet))
                    .background(RupiKuColors.White)
                    .navigationBarsPadding()
                    .padding(
                        start = RupiKuTokens.Space.Screen,
                        end = RupiKuTokens.Space.Screen,
                        top = RupiKuTokens.Space.Xxl,
                        bottom = RupiKuTokens.Login.SheetBottom,
                    ),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
            ) {
                when (state.step) {
                    LoginStep.SIGN_IN -> SignInSheet(state, onEvent)
                    LoginStep.CONSENT -> ConsentSheet(state, onEvent)
                }
            }
        }
    }
}

@Composable
private fun SignInHeader() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "Selamat datang\ndi RupiKu",
            style = RupiKuText.Display36,
            color = RupiKuColors.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(RupiKuTokens.Login.TitleGap))
        AssetCardStack()
        Spacer(Modifier.height(RupiKuTokens.Space.Xxl))
        Text(
            "Catat saldo per kantong, pasang bajet per kategori, dan tanya dulu sebelum belanja.",
            style = RupiKuText.Body15.copy(lineHeight = RupiKuTokens.Login.BodyLineHeight),
            color = RupiKuColors.GlassText,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = RupiKuTokens.Login.BodyMaxWidth),
        )
    }
}

/** Dua kartu miring (kuning, biru) di belakang kartu total aset. */
@Composable
private fun AssetCardStack() {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
    Box(Modifier.size(RupiKuTokens.Login.CardStackWidth, RupiKuTokens.Login.CardStackHeight)) {
        Box(
            Modifier.offset(x = RupiKuTokens.Login.BackCardInset).size(RupiKuTokens.Login.CardStackWidth - RupiKuTokens.Login.BackCardInset * 2, RupiKuTokens.Login.CardHeight)
                .rotate(-7f).clip(shape).background(RupiKuColors.Yellow),
        )
        Box(
            Modifier.offset(x = RupiKuTokens.Space.Lg, y = RupiKuTokens.Space.Xxxl).size(RupiKuTokens.Login.CardStackWidth - RupiKuTokens.Space.Lg * 2, RupiKuTokens.Login.CardHeight)
                .rotate(4f).clip(shape).background(RupiKuColors.BlueLight),
        )
        Column(
            Modifier
                .offset(y = RupiKuTokens.Login.FrontCardOffsetY)
                .fillMaxWidth()
                .height(RupiKuTokens.Login.FrontCardHeight)
                .clip(shape)
                .background(RupiKuColors.BlueDark)
                .border(1.dp, RupiKuColors.GlassBorder, shape)
                .padding(RupiKuTokens.Space.Screen),
        ) {
            Text("Total aset", style = RupiKuText.Caption13, color = RupiKuColors.GlassText)
            Text("Rp3.090.000", style = RupiKuText.Title24, color = RupiKuColors.White, modifier = Modifier.padding(top = RupiKuTokens.Space.Xs))
            Text("BCA · GoPay · Dompet", style = RupiKuText.Small12, color = RupiKuColors.GlassText, modifier = Modifier.padding(top = RupiKuTokens.Space.Md))
        }
    }
}

@Composable
private fun SignInSheet(state: LoginUiState, onEvent: (LoginEvent) -> Unit) {
    StepIndicator(2, 0)
    Text(
        "Langkah 1 dari 2",
        style = RupiKuText.Label14,
        color = RupiKuColors.Ink,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().offset(y = (-RupiKuTokens.Space.Xs)),
    )
    state.errorMessage?.let { NoticeBox(it, color = RupiKuColors.Error) }
    Button(
        onClick = { onEvent(LoginEvent.SignInClicked) },
        modifier = Modifier.fillMaxWidth().height(RupiKuTokens.Size.Control),
        enabled = !state.isSigningIn,
        shape = RoundedCornerShape(RupiKuTokens.Radius.Md),
        border = BorderStroke(1.dp, RupiKuColors.Line),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 6.dp,
            pressedElevation = 2.dp,
            disabledElevation = 0.dp,
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = RupiKuColors.IconBg,
            contentColor = RupiKuColors.Ink,
            disabledContainerColor = RupiKuColors.Disabled,
            disabledContentColor = RupiKuColors.Placeholder,
        ),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_google),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(RupiKuTokens.Space.Md))
        Text("Masuk dengan Google", style = RupiKuText.Button16)
    }
    Text(
        "Data keuanganmu tersimpan di HP ini.",
        style = RupiKuText.Caption13,
        color = RupiKuColors.Secondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ConsentHeader(state: LoginUiState) {
    Text("Satu langkah\nlagi", style = RupiKuText.Display36, color = RupiKuColors.White, modifier = Modifier.semantics { heading() })
    state.user?.let { user ->
        Row(
            Modifier.padding(top = RupiKuTokens.Space.Xxl),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            Box(
                Modifier.size(RupiKuTokens.Login.ConsentAvatar).clip(CircleShape).background(RupiKuColors.White),
                contentAlignment = Alignment.Center,
            ) { Text(user.initial, style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink) }
            Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs)) {
                Text(user.name, style = RupiKuText.Body15.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = RupiKuColors.White)
                Text("${user.email} · akun Google", style = RupiKuText.Caption13, color = RupiKuColors.GlassText)
            }
        }
    }
    Text(
        "Konfirmasi usia dan izin penyimpanan lokal supaya semua catatan keuanganmu tetap aman di HP ini.",
        style = RupiKuText.Body15.copy(lineHeight = RupiKuTokens.Login.BodyLineHeight),
        color = RupiKuColors.GlassText,
        modifier = Modifier
            .padding(top = RupiKuTokens.Space.Lg)
            .widthIn(max = RupiKuTokens.Login.BodyMaxWidth),
    )
}

@Composable
private fun ConsentSheet(state: LoginUiState, onEvent: (LoginEvent) -> Unit) {
    StepIndicator(2, 1)
    Text(
        "Langkah 2 dari 2",
        style = RupiKuText.Label14,
        color = RupiKuColors.Ink,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().offset(y = (-RupiKuTokens.Space.Xs)),
    )
    Text("Persetujuan", style = RupiKuText.Title18, color = RupiKuColors.Ink, modifier = Modifier.padding(top = RupiKuTokens.Space.Sm))
    CheckRow("Saya berusia 18 tahun ke atas.", state.ageConfirmed, { onEvent(LoginEvent.AgeChecked(it)) })
    CheckRow(
        "Saya setuju data keuangan disimpan di HP ini.",
        state.dataConsent,
        { onEvent(LoginEvent.DataConsentChecked(it)) },
        supporting = "Tanya RupiKu hanya menerima ringkasan angka, tanpa nama aset atau catatanmu.",
    )
    if (state.showConsentError) {
        NoticeBox("Centang kedua persetujuan untuk melanjutkan.", color = RupiKuColors.Error)
    } else {
        Text(
            "Kedua persetujuan wajib dicentang.",
            style = RupiKuText.Caption13,
            color = RupiKuColors.Secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    StartButton(state.canStart) { onEvent(LoginEvent.StartClicked) }
}

/** Tampak mati sampai kedua kotak dicentang (papan LoginF2Tolak), tetap bisa diketuk supaya pesan muncul. */
@Composable
private fun StartButton(ready: Boolean, onClick: () -> Unit) {
    PrimaryButton(
        "Mulai pakai RupiKu",
        onClick,
        trailingIcon = if (ready) Icons.AutoMirrored.Rounded.ArrowForward else null,
        muted = !ready,
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun LoginScreenPreview() {
    RupiKuTheme { LoginScreen(LoginUiState(step = LoginStep.CONSENT, user = SampleData.user, ageConfirmed = true), {}) }
}
