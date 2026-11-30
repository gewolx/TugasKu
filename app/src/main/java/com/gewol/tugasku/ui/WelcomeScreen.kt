package com.gewol.tugasku.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import kotlinx.coroutines.delay
import com.gewol.tugasku.R

enum class AuthProvider { GOOGLE, GITHUB }

/** Font tebal bundled untuk brand TugasKu; tidak mengikuti pilihan font global. */
private val BrandTitleFamily = FontFamily(Font(R.font.poppins_bold, FontWeight.Bold))

/**
 * Alur autentikasi dengan sampul editorial di awal.
 * Langkah: 0 = sampul, 1 = masuk, 2 = daftar, 3 = lupa kata sandi.
 */
@Composable
fun WelcomeFlow(
    onSocial: (AuthProvider) -> Unit,
    onEmailAuth: (signUp: Boolean, email: String, password: String) -> Unit,
    onResetPassword: (email: String, (PasswordResetResult) -> Unit) -> Unit,
    onOpenDocument: (LegalDocument) -> Unit,
    busy: Boolean = false,
    emailPrefill: String = "",
    requestEmailSignIn: Int = 0
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var resetEmail by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(requestEmailSignIn) {
        if (requestEmailSignIn > 0) step = 1
    }

    BackHandler(enabled = step != 0) {
        step = 0
    }

    AnimatedContent(
        targetState = step,
        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(200)) },
        label = "welcomeFlow"
    ) { s ->
        when (s) {
            0 -> WelcomeLandingScreen(
                onGetStarted = { step = 2 },
                onSignIn = { step = 1 },
                onSocial = onSocial,
                onOpenDocument = onOpenDocument,
                busy = busy
            )
            3 -> ForgotPasswordScreen(
                initialEmail = resetEmail,
                busy = busy,
                onBack = { step = 1 },
                onSend = onResetPassword
            )
            else -> EmailAuthScreen(
                signUp = s == 2,
                initialEmail = emailPrefill,
                onSwitchMode = { step = if (s == 2) 1 else 2 },
                onBack = { step = 0 },
                onSubmit = { email, password -> onEmailAuth(s == 2, email, password) },
                onForgotPassword = { email ->
                    resetEmail = email
                    step = 3
                },
                onSocial = onSocial,
                onOpenDocument = onOpenDocument,
                showBack = true,
                showSocial = true,
                busy = busy
            )
        }
    }
}

/**
 * Sampul:Ada foto tugas yang menumpuk dan orang yang kewalahan, dipasang
 * sebagai latar penuh dengan kartu tugas kaca di kanan atas serta panel aksi
 * melengkung di bawah. Foto: Pexels 6538616 (gratis, tanpa atribusi wajib).
 */
@Composable
private fun WelcomeLandingScreen(
    onGetStarted: () -> Unit,
    onSignIn: () -> Unit,
    onSocial: (AuthProvider) -> Unit,
    onOpenDocument: (LegalDocument) -> Unit,
    busy: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val hero = LocalHeroGradient.current
    val sheetColor = glassSurfaceColor()

    Box(Modifier.fillMaxSize().background(scheme.surface)) {
        Image(
            painter = painterResource(R.drawable.welcome_overwhelmed),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF06152C).copy(alpha = 0.12f),
                        Color(0xFF06152C).copy(alpha = 0.62f),
                        sheetColor.copy(alpha = 0.97f)
                    )
                )
            )
        )

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        stringResource(R.string.app_title),
                        color = Color.White,
                        fontFamily = BrandTitleFamily,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        stringResource(R.string.welcome_by_gewol),
                        color = (hero.lastOrNull() ?: scheme.primary).copy(alpha = 0.92f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.weight(0.72f))

            Column(Modifier.padding(horizontal = 24.dp)) {
                Text(
                    stringResource(R.string.welcome_headline),
                    color = (hero.lastOrNull() ?: Color.White).copy(alpha = 0.95f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.welcome_hero_headline),
                    color = Color.White,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(10.dp))
                WelcomeTypewriterText(
                    color = Color.White.copy(alpha = 0.80f),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                )
            }

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.28f)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(sheetColor)
                    .border(1.dp, glassBorderColor(), RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 24.dp)
                    .padding(top = 12.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .size(38.dp, 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(scheme.outline.copy(alpha = 0.35f))
                )
                WelcomeActionButton(
                    label = stringResource(R.string.auth_submit_sign_up),
                    onClick = onGetStarted,
                    enabled = !busy,
                    primary = true,
                    loading = busy,
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Email,
                            contentDescription = null,
                            tint = LocalContentColor.current,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
                WelcomeActionButton(
                    label = stringResource(R.string.welcome_sign_in),
                    onClick = onSignIn,
                    enabled = !busy,
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Person,
                            contentDescription = null,
                            tint = LocalContentColor.current,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
                AuthOrDivider()
                AuthProviderButton(
                    provider = AuthProvider.GOOGLE,
                    onClick = { onSocial(AuthProvider.GOOGLE) },
                    enabled = !busy
                )
                AuthProviderButton(
                    provider = AuthProvider.GITHUB,
                    onClick = { onSocial(AuthProvider.GITHUB) },
                    enabled = !busy
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { onOpenDocument(LegalDocument.TERMS) },
                        modifier = Modifier.heightIn(min = 44.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            stringResource(R.string.welcome_legal_terms),
                            color = scheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text("•", color = scheme.onSurfaceVariant, fontSize = 12.sp)
                    TextButton(
                        onClick = { onOpenDocument(LegalDocument.PRIVACY) },
                        modifier = Modifier.heightIn(min = 44.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            stringResource(R.string.welcome_legal_privacy),
                            color = scheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private val welcomeTypewriterPhrases = listOf(
    "Pantau tenggat, dapatkan pengingat, dan selesaikan tugas tepat waktu.",
    "Atur tugasmu, capai tujuanmu.",
    "Satu tugas selesai, satu langkah maju.",
    "Rencanakan harimu dengan lebih teratur.",
    "Mulai dari tugas kecil, raih hasil besar.",
    "Tetap fokus pada hal yang penting.",
    "Catat tugasmu, tenangkan pikiranmu.",
    "Sedikit demi sedikit, semua tugas selesai.",
    "Susun prioritas, gunakan waktumu dengan baik.",
    "Jangan tunda, mulai sekarang.",
    "Kerjakan hari ini, banggakan dirimu nanti.",
    "Waktunya mengubah rencana menjadi aksi.",
    "Selesaikan tugas dengan langkah terarah.",
    "Ingat tenggat, tetap semangat.",
    "Tugas tertata, hari terasa lebih ringan.",
    "Buat rencana, wujudkan satu per satu.",
    "Terus melangkah, kamu semakin dekat.",
    "Fokus sekarang, hasilnya terasa nanti.",
    "Setiap usaha membawa kemajuan.",
    "Kelola tugasmu, raih targetmu.",
    "Kamu bisa menyelesaikannya, mulai satu per satu."
)

@Composable
private fun WelcomeTypewriterText(
    color: Color,
    style: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier,
    phrases: List<String> = welcomeTypewriterPhrases
) {
    val context = LocalContext.current
    val reduceMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val accessibilityText = remember(phrases) { phrases.firstOrNull().orEmpty() }
    var shown by remember(phrases) { mutableStateOf("") }
    LaunchedEffect(phrases, reduceMotion) {
        if (phrases.isEmpty()) {
            shown = ""
            return@LaunchedEffect
        }
        if (reduceMotion) {
            shown = phrases.first()
            return@LaunchedEffect
        }
        var index = 0
        while (true) {
            val text = phrases[index % phrases.size]
            shown = ""
            for (i in text.indices) {
                delay(28)
                shown = text.substring(0, i + 1)
            }
            delay(1800)
            for (i in text.length - 1 downTo 0) {
                delay(14)
                shown = text.substring(0, i)
            }
            delay(350)
            index = (index + 1) % phrases.size
        }
    }

    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = accessibilityText }
    ) {
        val maxWidthPx = with(density) { maxWidth.roundToPx() }.coerceAtLeast(1)
        val reservedHeight = remember(phrases, style, density, maxWidthPx) {
            val maxHeightPx = phrases.maxOf { phrase ->
                measurer.measure(
                    text = phrase,
                    style = style,
                    constraints = androidx.compose.ui.unit.Constraints(maxWidth = maxWidthPx)
                ).size.height
            }
            with(density) { maxHeightPx.toDp() }
        }
        Box(Modifier.fillMaxWidth().height(reservedHeight)) {
            Text(
                text = shown.ifEmpty { " " },
                color = color,
                style = style
            )
        }
    }
}

@Composable
fun WelcomeScreen(
    onSignUpEmail: () -> Unit,
    onSignIn: () -> Unit,
    onSocial: (AuthProvider) -> Unit,
    onOpenDocument: (LegalDocument) -> Unit,
    busy: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val hero = LocalHeroGradient.current
    val sheetColor = glassSurfaceColor()
    val subtle = scheme.onSurfaceVariant
    val link = scheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(sheetColor)
    ) {
        // Hero mengikuti palet tema aktif; jika belum pernah dipilih, pakai default.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.35f)
                .background(Brush.linearGradient(hero))
        ) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 64.dp, y = (-72).dp)
                    .size(240.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            )
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 56.dp, y = 48.dp)
                    .size(150.dp)
                    .clip(CircleShape)
                    .background(hero[1].copy(alpha = 0.18f))
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .offset(y = (-8).dp)
                    .fillMaxWidth(0.52f)
                    .alpha(0.58f)
            ) {
                StackedTasksVisual()
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Text(
                    stringResource(R.string.app_title),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.weight(1f))
                Text(
                    stringResource(R.string.welcome_hero_headline),
                    color = Color.White,
                    fontSize = 40.sp,
                    lineHeight = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Start
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.welcome_subtitle),
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Start
                )
                Spacer(Modifier.height(24.dp))
            }
        }

        // Sheet aksi: Sign up biru penuh, Login putih bertepi, lalu opsi sosial.
        Column(
            modifier = Modifier
                .weight(1f)
                .offset(y = (-24).dp)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(sheetColor)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 28.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            WelcomeActionButton(
                label = stringResource(R.string.auth_submit_sign_up),
                onClick = onSignUpEmail,
                enabled = !busy,
                primary = true,
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Email,
                        contentDescription = null,
                        tint = LocalContentColor.current,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )
            Spacer(Modifier.height(12.dp))
            WelcomeActionButton(
                label = stringResource(R.string.welcome_sign_in),
                onClick = onSignIn,
                enabled = !busy,
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Person,
                        contentDescription = null,
                        tint = LocalContentColor.current,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )
            Spacer(Modifier.height(12.dp))
            WelcomeActionButton(
                label = stringResource(R.string.welcome_google),
                onClick = { onSocial(AuthProvider.GOOGLE) },
                enabled = !busy,
                leadingIcon = { GoogleMark(size = 26.dp) }
            )
            Spacer(Modifier.height(12.dp))
            WelcomeActionButton(
                label = stringResource(R.string.welcome_github),
                onClick = { onSocial(AuthProvider.GITHUB) },
                enabled = !busy,
                leadingIcon = { GitHubMark(size = 26.dp) }
            )

            if (busy) {
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.auth_busy),
                    style = MaterialTheme.typography.bodySmall,
                    color = subtle
                )
            }

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { onOpenDocument(LegalDocument.TERMS) },
                    modifier = Modifier.heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        stringResource(R.string.welcome_legal_terms),
                        color = link,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text("•", color = subtle, fontSize = 12.sp)
                TextButton(
                    onClick = { onOpenDocument(LegalDocument.PRIVACY) },
                    modifier = Modifier.heightIn(min = 44.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        stringResource(R.string.welcome_legal_privacy),
                        color = link,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WelcomeActionButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    primary: Boolean = false,
    loading: Boolean = false,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val (ambient, spot) = softShadowColors()
    val secondarySurface = glassSurfaceColor()
    val secondaryBorder = if (LocalGlassDark.current) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color(0xFFDDE2F0)
    }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = ambient,
                spotColor = spot
            ),
        shape = RoundedCornerShape(16.dp),
        border = if (primary) null else BorderStroke(1.dp, secondaryBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (primary) scheme.primary else secondarySurface,
            contentColor = if (primary) scheme.onPrimary else scheme.onSurface,
            disabledContainerColor = scheme.surfaceContainer,
            disabledContentColor = scheme.onSurfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = LocalContentColor.current
                    )
                } else {
                    leadingIcon()
                }
            }
            Text(
                label,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Tombol aksi utama polos, mengikuti primary tema aktif. */
@Composable
private fun AuthSubmitButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    loading: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val (ambient, spot) = softShadowColors()
    val shape = RoundedCornerShape(14.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(10.dp, shape, ambientColor = ambient, spotColor = spot),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = scheme.primary,
            contentColor = scheme.onPrimary,
            disabledContainerColor = scheme.surfaceContainer,
            disabledContentColor = scheme.onSurfaceVariant
        )
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = scheme.onPrimary
            )
        } else {
            Text(label, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

/** Pemisah dengan garis tipis di kedua sisi. */
@Composable
private fun AuthOrDivider(label: String? = null) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = scheme.outline.copy(alpha = 0.28f)
        )
        Text(
            (label ?: stringResource(R.string.auth_or_continue)).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant.copy(alpha = 0.9f),
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = scheme.outline.copy(alpha = 0.28f)
        )
    }
}

/** Tombol provider ringkas untuk form daftar yang lebih minimal. */
@Composable
private fun AuthProviderCompactButton(
    provider: AuthProvider,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val border = scheme.outline.copy(alpha = if (LocalGlassDark.current) 0.22f else 0.18f)
    val shape = RoundedCornerShape(14.dp)
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = shape,
        border = BorderStroke(1.dp, border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.Transparent,
            contentColor = scheme.onSurface,
            disabledContainerColor = scheme.surfaceContainer,
            disabledContentColor = scheme.onSurfaceVariant
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (provider) {
                AuthProvider.GOOGLE -> GoogleMark(size = 20.dp)
                AuthProvider.GITHUB -> GitHubMark(size = 20.dp)
            }
            Text(
                stringResource(
                    if (provider == AuthProvider.GOOGLE) R.string.welcome_google else R.string.welcome_github
                ),
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Tombol provider dengan mark resmi: Google empat warna, GitHub putih di bidang gelap. */
@Composable
private fun AuthProviderButton(
    provider: AuthProvider,
    onClick: () -> Unit,
    enabled: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val (ambient, spot) = softShadowColors()
    val border = if (LocalGlassDark.current) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color(0xFFDDE2F0)
    }
    val shape = RoundedCornerShape(16.dp)

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(8.dp, shape, ambientColor = ambient, spotColor = spot),
        shape = shape,
        border = BorderStroke(1.dp, border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = glassSurfaceColor(),
            contentColor = scheme.onSurface,
            disabledContainerColor = scheme.surfaceContainer,
            disabledContentColor = scheme.onSurfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (provider) {
                AuthProvider.GOOGLE -> GoogleMark(size = 26.dp)
                AuthProvider.GITHUB -> GitHubMark(size = 26.dp)
            }
            Text(
                stringResource(
                    if (provider == AuthProvider.GOOGLE) {
                        R.string.welcome_google
                    } else {
                        R.string.welcome_github
                    }
                ),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Tiga kartu tugas yang ditumpuk miring, dengan lencana centang melayang. */
@Composable
private fun StackedTasksVisual(modifier: Modifier = Modifier) {
    val hero = LocalHeroGradient.current
    val (ambient, spot) = softShadowColors()
    Box(
        modifier = modifier.height(250.dp),
        contentAlignment = Alignment.Center
    ) {
        MiniTaskCard(
            title = stringResource(R.string.welcome_sample_3),
            subject = stringResource(R.string.welcome_subject_3),
            accent = Teal,
            progress = 0.2f,
            modifier = Modifier
                .offset(x = 14.dp, y = (-62).dp)
                .rotate(7f)
        )
        MiniTaskCard(
            title = stringResource(R.string.welcome_sample_2),
            subject = stringResource(R.string.welcome_subject_2),
            accent = Amber,
            progress = 0.5f,
            modifier = Modifier
                .offset(x = (-12).dp, y = (-22).dp)
                .rotate(-5f)
        )
        MiniTaskCard(
            title = stringResource(R.string.welcome_sample_1),
            subject = stringResource(R.string.welcome_subject_1),
            accent = hero[0],
            progress = 1f,
            done = true,
            modifier = Modifier
                .offset(x = 0.dp, y = 24.dp)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-6).dp, y = (-6).dp)
                .shadow(8.dp, CircleShape, ambientColor = ambient, spotColor = spot)
                .size(48.dp)
                .clip(CircleShape)
                .background(hero[0]),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
private fun MiniTaskCard(
    title: String,
    subject: String,
    accent: Color,
    progress: Float,
    modifier: Modifier = Modifier,
    done: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    GlassSurface(
        modifier = modifier
            .fillMaxWidth(0.82f)
            .shadow(10.dp, shape, ambientColor = accent, spotColor = accent),
        shape = shape
    ) {
        Row(Modifier.height(88.dp)) {
            Box(
                Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (done) accent else Color.Transparent)
                        .border(2.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (done) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    SubjectChip(subject, emptyMap())
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(scheme.surfaceVariant)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(progress)
                                .fillMaxHeight()
                                .background(accent)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = glassSurfaceColor(0.94f),
    unfocusedContainerColor = glassSurfaceColor(0.94f),
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = if (LocalGlassDark.current) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color(0xFFDDE2F0)
    },
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary
)

/**
 * Form masuk/daftar dengan kartu soft-3D: judul, dua kolom, aksi utama penuh,
 * tautan lupa kata sandi, opsi sosial, dan tautan legal. Seluruh teks lokal.
 */
@Composable
fun EmailAuthScreen(
    signUp: Boolean,
    onSwitchMode: () -> Unit,
    onBack: () -> Unit,
    onSubmit: (email: String, password: String) -> Unit,
    onForgotPassword: (email: String) -> Unit,
    onSocial: (AuthProvider) -> Unit = {},
    onOpenDocument: (LegalDocument) -> Unit = {},
    showBack: Boolean = true,
    showSocial: Boolean = false,
    busy: Boolean = false,
    initialEmail: String = ""
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val authPrefs = remember {
        context.getSharedPreferences("tugasku_auth_prefs", Context.MODE_PRIVATE)
    }
    var rememberEmail by rememberSaveable {
        mutableStateOf(authPrefs.getBoolean("remember_email", false))
    }
    var email by rememberSaveable(initialEmail) {
        mutableStateOf(
            initialEmail.ifBlank {
                if (rememberEmail) authPrefs.getString("remembered_email", "").orEmpty() else ""
            }
        )
    }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var submitted by rememberSaveable { mutableStateOf(false) }

    val emailOk = android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val passwordOk = password.length >= 6
    val confirmOk = !signUp || confirm == password
    val fieldShape = RoundedCornerShape(14.dp)

    Box(Modifier.fillMaxSize()) {
        GlassBackdrop(LocalHeroGradient.current, LocalGlassDark.current)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                elevation = if (signUp) 10.dp else 16.dp
            ) {
                Column(
                    modifier = Modifier.padding(if (signUp) 20.dp else 22.dp),
                    verticalArrangement = Arrangement.spacedBy(if (signUp) 12.dp else 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showBack) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = stringResource(R.string.back)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        if (!signUp) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.app_title),
                                    fontFamily = BrandTitleFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.5).sp,
                                    color = scheme.primary
                                )
                                Text(
                                    stringResource(R.string.welcome_by_gewol),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }

                    Text(
                        stringResource(if (signUp) R.string.auth_sign_up_title else R.string.auth_sign_in_title),
                        fontSize = if (signUp) 26.sp else 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = scheme.onSurface
                    )
                    Text(
                        stringResource(if (signUp) R.string.welcome_subtitle else R.string.auth_sign_in_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        lineHeight = 20.sp
                    )

                    if (!signUp) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Brush.linearGradient(LocalHeroGradient.current))
                        )
                    }

                    if (signUp && showSocial) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AuthProviderCompactButton(
                                provider = AuthProvider.GOOGLE,
                                onClick = { onSocial(AuthProvider.GOOGLE) },
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            )
                            AuthProviderCompactButton(
                                provider = AuthProvider.GITHUB,
                                onClick = { onSocial(AuthProvider.GITHUB) },
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        AuthOrDivider(label = stringResource(R.string.welcome_sign_up_email))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(stringResource(R.string.auth_email)) },
                        leadingIcon = if (signUp) null else {
                            {
                                Icon(
                                    Icons.Outlined.Email,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        singleLine = true,
                        isError = submitted && !emailOk,
                        supportingText = if (submitted && !emailOk) {
                            { Text(stringResource(R.string.auth_error_email)) }
                        } else null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        colors = authFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = fieldShape
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.auth_password)) },
                        leadingIcon = if (signUp) null else {
                            {
                                Icon(
                                    Icons.Outlined.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        singleLine = true,
                        isError = submitted && !passwordOk,
                        supportingText = when {
                            signUp && submitted && !passwordOk -> {
                                { Text(stringResource(R.string.auth_error_password)) }
                            }
                            signUp -> {
                                { Text(stringResource(R.string.auth_error_password), color = scheme.onSurfaceVariant) }
                            }
                            submitted && !passwordOk -> {
                                { Text(stringResource(R.string.auth_error_password)) }
                            }
                            else -> null
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = if (signUp) ImeAction.Next else ImeAction.Done
                        ),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = stringResource(
                                        if (showPassword) R.string.auth_hide_password else R.string.auth_show_password
                                    )
                                )
                            }
                        },
                        colors = authFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = fieldShape
                    )

                    if (!signUp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = rememberEmail,
                                    onCheckedChange = { checked ->
                                        rememberEmail = checked
                                        authPrefs.edit().putBoolean("remember_email", checked).apply()
                                        if (!checked) authPrefs.edit().remove("remembered_email").apply()
                                    }
                                )
                                Text(
                                    stringResource(R.string.auth_remember_email),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { onForgotPassword(email) },
                                enabled = !busy,
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    stringResource(R.string.auth_forgot_password),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    if (signUp) {
                        OutlinedTextField(
                            value = confirm,
                            onValueChange = { confirm = it },
                            label = { Text(stringResource(R.string.auth_confirm_password)) },
                            singleLine = true,
                            isError = (submitted || confirm.isNotBlank()) && !confirmOk,
                            supportingText = if (confirm.isNotBlank() && !confirmOk) {
                                { Text(stringResource(R.string.auth_error_mismatch)) }
                            } else null,
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            colors = authFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = fieldShape
                        )
                    }

                    AuthSubmitButton(
                        label = stringResource(
                            if (signUp) R.string.auth_submit_sign_up else R.string.auth_submit_sign_in
                        ),
                        onClick = {
                            submitted = true
                            if (emailOk && passwordOk && confirmOk) {
                                authPrefs.edit().putBoolean("remember_email", rememberEmail).apply()
                                if (rememberEmail) {
                                    authPrefs.edit().putString("remembered_email", email.trim()).apply()
                                } else {
                                    authPrefs.edit().remove("remembered_email").apply()
                                }
                                onSubmit(email.trim(), password)
                            }
                        },
                        enabled = !busy,
                        loading = busy
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(
                                if (signUp) R.string.welcome_have_account else R.string.auth_no_account
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = onSwitchMode,
                            enabled = !busy,
                            modifier = Modifier.heightIn(min = 44.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(
                                stringResource(
                                    if (signUp) R.string.welcome_sign_in else R.string.auth_submit_sign_up
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!signUp && showSocial) {
                        AuthOrDivider()
                        AuthProviderButton(
                            provider = AuthProvider.GOOGLE,
                            onClick = { onSocial(AuthProvider.GOOGLE) },
                            enabled = !busy
                        )
                        AuthProviderButton(
                            provider = AuthProvider.GITHUB,
                            onClick = { onSocial(AuthProvider.GITHUB) },
                            enabled = !busy
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { onOpenDocument(LegalDocument.TERMS) },
                            modifier = Modifier.heightIn(min = 44.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(
                                stringResource(R.string.welcome_legal_terms),
                                color = scheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text("•", color = scheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 11.sp)
                        TextButton(
                            onClick = { onOpenDocument(LegalDocument.PRIVACY) },
                            modifier = Modifier.heightIn(min = 44.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(
                                stringResource(R.string.welcome_legal_privacy),
                                color = scheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
