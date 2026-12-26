@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.nucleus.rupiku.ui.login

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.IntroCardBoundsTransform
import com.nucleus.rupiku.ui.components.LocalIntroVisibilityScope
import com.nucleus.rupiku.ui.components.LocalSharedTransitionScope
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.RupiKuBackground
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.WhiteSheetPanel
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private enum class LegalDoc(
    val title: String,
    val icon: ImageVector,
    val body: String,
) {
    TERMS(
        title = "Ketentuan Layanan",
        icon = Icons.Rounded.Description,
        body = "RupiKu ditujukan untuk pengguna berusia minimal 18 tahun sebagai alat bantu pencatatan keuangan pribadi. " +
            "Semua angka, saldo kantong, dan bajet dicatat secara mandiri oleh pengguna tanpa koneksi langsung ke rekening bank.",
    ),
    PRIVACY(
        title = "Kebijakan Privasi",
        icon = Icons.Rounded.PrivacyTip,
        body = "Seluruh catatan transaksi, aset, dan bajet disimpan secara lokal di perangkatmu. " +
            "Saat memakai fitur Tanya RupiKu, aplikasi hanya mengirimkan ringkasan angka tanpa nama aset, catatan pribadi, ataupun alamat email.",
    ),
}

/** Layar masuk RupiKu: lembar putih menempel di bawah dan setinggi isinya, bukan mengisi sisa layar. */
@Composable
fun LoginScreen(state: LoginUiState, onEvent: (LoginEvent) -> Unit, modifier: Modifier = Modifier) {
    var activeLegalDoc by remember { mutableStateOf<LegalDoc?>(null) }

    RupiKuBackground(modifier) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .statusBarsPadding()
                    .padding(
                        top = RupiKuTokens.Space.Xxl,
                        bottom = RupiKuTokens.Space.Lg,
                        start = RupiKuTokens.Space.Screen,
                        end = RupiKuTokens.Space.Screen,
                    )
                    .weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                SignInHeader()
            }
            WhiteSheetPanel(
                sharedKey = SharedTransitionKeys.WHITE_PANEL,
                modifier = Modifier.fillMaxWidth(),
                fillHeight = false,
                contentModifier = Modifier
                    .navigationBarsPadding()
                    .padding(
                        start = RupiKuTokens.Space.Screen,
                        end = RupiKuTokens.Space.Screen,
                        top = RupiKuTokens.Space.Xxl,
                        bottom = RupiKuTokens.Space.Xxl,
                    ),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
            ) {
                SignInSheet(
                    state = state,
                    onEvent = onEvent,
                    onOpenLegal = { activeLegalDoc = it },
                )
            }
        }
    }

    activeLegalDoc?.let { doc ->
        LegalInfoDialog(doc = doc, onDismiss = { activeLegalDoc = null })
    }
}

@Composable
private fun SignInHeader() {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "Selamat datang\ndi RupiKu",
            style = RupiKuText.Display36,
            color = RupiKuColors.HeaderText,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(RupiKuTokens.Space.Xxl))
        AssetCardStack()
        Spacer(Modifier.height(RupiKuTokens.Space.Screen))
        Text(
            "Catat saldo per kantong, pasang bajet per kategori, dan tanya dulu sebelum belanja.",
            style = RupiKuText.Body15.copy(lineHeight = RupiKuTokens.Login.BodyLineHeight),
            color = RupiKuColors.GlassText,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = RupiKuTokens.Login.BodyMaxWidth),
        )
        Spacer(Modifier.height(RupiKuTokens.Space.Lg))
        Row(
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FeatureGlassChip(Icons.Rounded.AccountBalanceWallet, "Kantong")
            FeatureGlassChip(Icons.Rounded.PieChart, "Bajet")
            FeatureGlassChip(Icons.Rounded.AutoAwesome, "Tanya AI")
        }
    }
}

@Composable
private fun FeatureGlassChip(icon: ImageVector, label: String) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(RupiKuColors.GlassFill)
            .border(1.dp, RupiKuColors.GlassBorder, CircleShape)
            .padding(horizontal = RupiKuTokens.Space.Md, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = RupiKuColors.HeaderText, modifier = Modifier.size(14.dp))
        Text(label, style = RupiKuText.Small12.copy(fontWeight = FontWeight.Medium), color = RupiKuColors.HeaderText)
    }
}

/** Dua kartu miring (kuning, biru) di belakang kartu total aset, terhubung Shared Element dari Intro. */
@Composable
private fun AssetCardStack() {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
    val sharedScope = LocalSharedTransitionScope.current
    val introScope = LocalIntroVisibilityScope.current

    @Composable
    fun Modifier.introShared(key: String): Modifier =
        if (sharedScope != null && introScope != null) {
            with(sharedScope) {
                sharedElement(
                    sharedContentState = rememberSharedContentState(key = key),
                    animatedVisibilityScope = introScope,
                    boundsTransform = IntroCardBoundsTransform,
                )
            }
        } else {
            this
        }

    Box(Modifier.size(RupiKuTokens.Login.CardStackWidth, RupiKuTokens.Login.CardStackHeight)) {
        Box(
            Modifier
                .offset(x = RupiKuTokens.Login.BackCardInset)
                .size(RupiKuTokens.Login.CardStackWidth - RupiKuTokens.Login.BackCardInset * 2, RupiKuTokens.Login.CardHeight)
                .introShared(SharedTransitionKeys.INTRO_CARD_YELLOW)
                .rotate(-7f)
                .clip(shape)
                .background(RupiKuColors.Yellow),
        )
        Box(
            Modifier
                .offset(x = RupiKuTokens.Space.Lg, y = RupiKuTokens.Space.Xxxl)
                .size(RupiKuTokens.Login.CardStackWidth - RupiKuTokens.Space.Lg * 2, RupiKuTokens.Login.CardHeight)
                .introShared(SharedTransitionKeys.INTRO_CARD_BLUE)
                .rotate(4f)
                .clip(shape)
                .background(RupiKuColors.BlueLight),
        )
        Column(
            Modifier
                .offset(y = RupiKuTokens.Login.FrontCardOffsetY)
                .fillMaxWidth()
                .height(RupiKuTokens.Login.FrontCardHeight)
                .introShared(SharedTransitionKeys.INTRO_CARD_NAVY)
                .clip(shape)
                .background(RupiKuColors.BlueDark)
                .border(1.dp, RupiKuColors.WhiteStatic.copy(alpha = 0.16f), shape)
                .padding(RupiKuTokens.Space.Screen),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Total aset", style = RupiKuText.Caption13, color = RupiKuColors.WhiteStatic.copy(alpha = 0.72f))
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(RupiKuColors.PocketChip)
                        .padding(horizontal = RupiKuTokens.Space.Sm, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(0xFF8FD3A8)))
                    Text("3 sumber", style = RupiKuText.Small12, color = RupiKuColors.WhiteStatic)
                }
            }
            Text("Rp3.090.000", style = RupiKuText.Title24, color = RupiKuColors.WhiteStatic, modifier = Modifier.padding(top = RupiKuTokens.Space.Xs))
            Text("BCA · GoPay · Dompet", style = RupiKuText.Small12, color = RupiKuColors.WhiteStatic.copy(alpha = 0.72f), modifier = Modifier.padding(top = RupiKuTokens.Space.Md))
        }
    }
}

@Composable
private fun SignInSheet(
    state: LoginUiState,
    onEvent: (LoginEvent) -> Unit,
    onOpenLegal: (LegalDoc) -> Unit,
) {
    state.errorMessage?.let { NoticeBox(it, color = RupiKuColors.Error) }
    val googleInteraction = remember { MutableInteractionSource() }
    Button(
        onClick = { onEvent(LoginEvent.SignInClicked) },
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .squishyPress(googleInteraction),
        enabled = !state.isSigningIn,
        interactionSource = googleInteraction,
        shape = CircleShape,
        border = BorderStroke(1.2.dp, RupiKuColors.Disabled),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = RupiKuColors.White,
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
        Text(if (state.errorMessage == null) "Masuk dengan Google" else "Coba lagi", style = RupiKuText.Button16)
    }
    OutlineButton(
        text = "Lanjut tanpa akun",
        onClick = { onEvent(LoginEvent.GuestClicked) },
        enabled = !state.isSigningIn,
    )
    Text(
        "Tanpa akun, semua catatan hanya tersimpan di HP ini. Kamu bisa masuk kapan saja lewat menu Lainnya.",
        style = RupiKuText.Small12.copy(lineHeight = 18.sp),
        color = RupiKuColors.Secondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs),
    ) {
        Text(
            "Dengan melanjutkan, kamu memahami dan menyetujui Ketentuan Layanan serta Kebijakan Privasi RupiKu.",
            style = RupiKuText.Small12.copy(lineHeight = 18.sp),
            color = RupiKuColors.Secondary,
            textAlign = TextAlign.Center,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegalLinkText("Ketentuan Layanan") { onOpenLegal(LegalDoc.TERMS) }
            Text("·", style = RupiKuText.Small12, color = RupiKuColors.Placeholder)
            LegalLinkText("Kebijakan Privasi") { onOpenLegal(LegalDoc.PRIVACY) }
        }
    }
}

@Composable
private fun LegalLinkText(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .heightIn(min = RupiKuTokens.Size.MinTouch)
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Sm))
            .squishyClickable(onClick = onClick)
            .padding(horizontal = RupiKuTokens.Space.Xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = RupiKuText.Small12.copy(
                fontWeight = FontWeight.Medium,
                textDecoration = TextDecoration.Underline,
            ),
            color = RupiKuColors.Ink,
        )
    }
}

@Composable
private fun LegalInfoDialog(doc: LegalDoc, onDismiss: () -> Unit) {
    StepBottomSheet(
        title = doc.title,
        titleLeading = {
            IconCircle(
                icon = doc.icon,
                size = 32.dp,
                containerColor = RupiKuColors.Note,
                contentColor = RupiKuColors.Ink,
            )
        },
        onClose = onDismiss,
        primaryLabel = "Mengerti",
        onPrimary = onDismiss,
    ) {
        Text(
            doc.body,
            style = RupiKuText.Body15,
            color = RupiKuColors.Secondary,
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun LoginScreenPreview() {
    RupiKuTheme { LoginScreen(LoginUiState(), {}) }
}
