package com.gewol.tugasku.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gewol.tugasku.R
import kotlinx.coroutines.delay

/** Hasil pengiriman email reset. Pesan error sudah aman untuk pengguna. */
sealed interface PasswordResetResult {
    data object Sent : PasswordResetResult
    data class Error(val message: String) : PasswordResetResult
}

/**
 * Halaman “Lupa kata sandi” yang berdiri sendiri.
 *
 * Form dan konfirmasi sengaja dipisah supaya pengguna tidak mengira email
 * benar-benar terkirim ke alamat yang tidak terdaftar. Pesan konfirmasi
 * memakai kalimat bersyarat agar tidak membocorkan keberadaan akun.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgotPasswordScreen(
    initialEmail: String,
    busy: Boolean,
    onBack: () -> Unit,
    onSend: (String, (PasswordResetResult) -> Unit) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var phase by rememberSaveable { mutableIntStateOf(0) } // 0 = form, 1 = konfirmasi
    var errorText by rememberSaveable { mutableStateOf("") }
    var cooldown by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(cooldown) {
        if (cooldown > 0) {
            delay(1_000)
            cooldown -= 1
        }
    }

    val emailOk = android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

    fun submit() {
        submitted = true
        if (!emailOk || busy) return
        errorText = ""
        onSend(email.trim()) { result ->
            when (result) {
                PasswordResetResult.Sent -> {
                    phase = 1
                    cooldown = 60
                }
                is PasswordResetResult.Error -> errorText = result.message
            }
        }
    }

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reset_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                colors = glassTopBarColors()
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(scheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = null,
                            tint = scheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.reset_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.reset_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            AnimatedContent(
                targetState = phase,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "resetPhase"
            ) { currentPhase ->
                if (currentPhase == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it; errorText = "" },
                            label = { Text(stringResource(R.string.auth_email)) },
                            singleLine = true,
                            isError = submitted && !emailOk,
                            supportingText = if (submitted && !emailOk) {
                                { Text(stringResource(R.string.auth_error_email)) }
                            } else null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium
                        )

                        if (errorText.isNotBlank()) {
                            Text(
                                text = errorText,
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.error
                            )
                        }

                        Button(
                            onClick = { submit() },
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = MaterialTheme.shapes.large
                        ) {
                            if (busy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = scheme.onPrimary
                                )
                                Spacer(Modifier.width(10.dp))
                            }
                            Text(
                                text = stringResource(if (busy) R.string.reset_sending else R.string.reset_send),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = scheme.primaryContainer,
                                contentColor = scheme.onPrimaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = stringResource(R.string.reset_email_sent_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.reset_confirmation),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                HorizontalDivider(color = scheme.outlineVariant)
                                Text(
                                    text = stringResource(R.string.reset_check_inbox),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { submit() },
                            enabled = cooldown == 0 && !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Text(
                                text = if (cooldown > 0) {
                                    stringResource(R.string.reset_resend_countdown, cooldown)
                                } else {
                                    stringResource(R.string.reset_resend)
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }

                        TextButton(
                            onClick = {
                                phase = 0
                                errorText = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.reset_change_email))
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            TextButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.reset_back_to_sign_in))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
