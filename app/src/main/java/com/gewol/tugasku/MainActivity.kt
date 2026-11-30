
package com.gewol.tugasku

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.gewol.tugasku.auth.AuthErrorMapper
import com.gewol.tugasku.auth.AuthMessage
import com.gewol.tugasku.auth.AuthPolicy
import com.gewol.tugasku.auth.ResetFailureKind
import com.gewol.tugasku.ui.AboutScreen
import com.gewol.tugasku.ui.AiChatScreen
import com.gewol.tugasku.ui.ArchiveScreen
import com.gewol.tugasku.ui.DriveOperation
import com.gewol.tugasku.ui.DrivePermissionDialog
import com.gewol.tugasku.ui.DriveProgressDialog
import com.gewol.tugasku.ui.DriveProgressState
import com.gewol.tugasku.ui.AuthProvider
import com.gewol.tugasku.ui.LegalDocument
import com.gewol.tugasku.ui.LegalDocumentScreen
import com.gewol.tugasku.ui.PasswordResetResult
import com.gewol.tugasku.ui.WelcomeFlow
import com.gewol.tugasku.ui.CalendarScreen
import com.gewol.tugasku.ui.NotificationScreen
import com.gewol.tugasku.ui.SettingsScreen
import com.gewol.tugasku.ui.formatDate
import com.gewol.tugasku.ui.StatsScreen
import com.gewol.tugasku.ui.TrashScreen
import com.gewol.tugasku.ui.TaskEditorScreen
import com.gewol.tugasku.ui.TaskListScreen
import com.gewol.tugasku.ui.TugasKuBottomBar
import com.gewol.tugasku.ui.TugasKuTab
import com.gewol.tugasku.ui.TugasKuTheme
import com.gewol.tugasku.ui.UpdateDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

private fun formatBackupBytes(value: Long): String = when {
    value < 1024L -> "$value B"
    value < 1024L * 1024L -> "${value / 1024L} KB"
    else -> "${value / (1024L * 1024L)} MB"
}

class MainActivity : ComponentActivity() {
    private val vm: TaskViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onResume() {
        super.onResume()
        vm.reload()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShare(intent)
    }

    private fun handleShare(intent: Intent?) {
        ShareIntake.parse(intent, this)?.let { vm.receiveShare(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // App Check: release pakai Play Integrity; debug pakai Debug provider.
        // Token debug muncul di Logcat ("debug secret"), daftarkan di Firebase Console
        // agar build debug tetap lolos saat enforcement aktif.
        val isDebug = (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        Firebase.appCheck.installAppCheckProviderFactory(
            if (isDebug) {
                DebugAppCheckProviderFactory.getInstance()
            } else {
                PlayIntegrityAppCheckProviderFactory.getInstance()
            }
        )

        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        DigestScheduler.schedule(this)
        if (savedInstanceState == null) handleShare(intent)
        setContent {
            TugasKuApp(vm)
        }
    }
}

private const val NONE = -2L
private const val NEW = -1L

/** Draf berbagi tetap ada saat layar diputar atau proses dimulai ulang: Uri disimpan sebagai teks. */
private val aiFileSaver = mapSaver<AiFile?>(
    save = { file ->
        if (file == null) {
            emptyMap<String, Any?>()
        } else {
            mapOf<String, Any?>(
                "uri" to file.uri.toString(),
                "name" to file.name,
                "mime" to file.mime.orEmpty(),
                "seq" to file.seq,
                "size" to file.sizeBytes
            )
        }
    },
    restore = { map ->
        val uri = map["uri"] as? String
        if (uri.isNullOrEmpty()) {
            null
        } else {
            AiFile(
                uri = Uri.parse(uri),
                name = map["name"] as? String ?: "berkas",
                mime = (map["mime"] as? String)?.takeIf { it.isNotEmpty() },
                seq = map["seq"] as? Long ?: 0L,
                sizeBytes = map["size"] as? Long ?: -1L
            )
        }
    }
)

private val sharedTaskSaver = mapSaver<SharedTask?>(
    save = { task ->
        if (task == null) {
            emptyMap<String, Any?>()
        } else {
            mapOf<String, Any?>(
                "title" to task.title,
                "note" to task.note,
                "raw" to task.raw,
                "seq" to task.seq,
                "fileUri" to task.file?.uri?.toString().orEmpty(),
                "fileName" to task.file?.name.orEmpty(),
                "fileMime" to task.file?.mime.orEmpty(),
                "fileSeq" to (task.file?.seq ?: 0L),
                "fileSize" to (task.file?.sizeBytes ?: -1L)
            )
        }
    },
    restore = { map ->
        val raw = map["raw"] as? String
        if (raw.isNullOrEmpty() && (map["fileUri"] as? String).isNullOrEmpty()) {
            null
        } else {
            val fileUri = map["fileUri"] as? String
            val file = if (fileUri.isNullOrEmpty()) {
                null
            } else {
                AiFile(
                    uri = Uri.parse(fileUri),
                    name = map["fileName"] as? String ?: "berkas",
                    mime = (map["fileMime"] as? String)?.takeIf { it.isNotEmpty() },
                    seq = map["fileSeq"] as? Long ?: 0L,
                    sizeBytes = map["fileSize"] as? Long ?: -1L
                )
            }
            SharedTask(
                title = map["title"] as? String ?: "",
                note = map["note"] as? String ?: "",
                raw = raw.orEmpty(),
                seq = map["seq"] as? Long ?: 0L,
                file = file
            )
        }
    }
)

private data class PendingProviderLink(
    val credential: AuthCredential,
    val providerId: String
)

private fun bottomTabIndex(screen: Int): Int? = when (screen) {
    0 -> 0 // Tugas
    1 -> 1 // Kalender
    8 -> 2 // AI
    6 -> 3 // Statistik
    4 -> 4 // Pengaturan
    else -> null
}

private fun screenDepth(screen: Int): Int = when (screen) {
    0, 1, 6, 4, 8 -> 0
    2, 5 -> 2
    else -> 1
}

@Composable
fun TugasKuApp(vm: TaskViewModel = viewModel()) {
    val context = LocalContext.current

    var showWelcome by rememberSaveable {
        mutableStateOf(!SessionStore.hasEntered(context))
    }
    var authBusy by remember { mutableStateOf(false) }
    // Profil Google dari Credential Manager dipakai sebagai cadangan bila
    // FirebaseUser tidak membawa photoUrl (misalnya saat login via ID token).
    var lastGoogleUser by remember { mutableStateOf<GoogleUser?>(null) }
    // 0 = tertutup, 1 = Syarat & Ketentuan, 2 = Kebijakan Privasi.
    var legalStep by rememberSaveable { mutableIntStateOf(0) }
    val legalDocument: LegalDocument? = when (legalStep) {
        1 -> LegalDocument.TERMS
        2 -> LegalDocument.PRIVACY
        else -> null
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { }

    // Penjelasan singkat sebelum dialog sistem Android 13+ muncul.
    var showNotificationRationale by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    // Pemetaan error dipindah ke AuthErrorMapper agar bisa diuji tanpa Android.
    // MainActivity hanya menerjemahkan resource ke teks dan menampilkan Toast.
    val resolveAuthMessage: (AuthMessage) -> String = { message ->
        when (message) {
            is AuthMessage.Res -> context.applicationContext.getString(message.id)
            is AuthMessage.Text -> message.value
        }
    }

    val firebaseErrorMessage: (Throwable) -> String = { error ->
        resolveAuthMessage(AuthMessage.Res(AuthErrorMapper.firebaseErrorRes(error)))
    }

    val showAuthError: (Throwable, Int) -> Unit = { error, fallback ->
        val code = AuthErrorMapper.normalizeCode(error)
        if (code.isNotBlank()) {
            android.util.Log.w("Auth", "Auth error code=$code fallback=$fallback", error)
        } else {
            android.util.Log.w("Auth", "Auth error fallback=$fallback", error)
        }
        Toast.makeText(
            context,
            resolveAuthMessage(AuthErrorMapper.authMessage(error, fallback)),
            Toast.LENGTH_LONG
        ).show()
    }

    val showToast: (Int) -> Unit = { res ->
        Toast.makeText(context, context.applicationContext.getString(res), Toast.LENGTH_SHORT).show()
    }

    var pendingProviderLink by remember { mutableStateOf<PendingProviderLink?>(null) }
    var linkMethods by remember { mutableStateOf<List<String>>(emptyList()) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkEmailPrefill by remember { mutableStateOf("") }
    var emailSignInRequest by remember { mutableIntStateOf(0) }

    val applySession: (FirebaseUser, String) -> Unit = { user, providerId ->
        SessionStore.enterFirebase(
            context,
            user.uid,
            user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@").orEmpty(),
            user.email ?: "",
            user.photoUrl?.toString()
                ?: if (providerId == PROVIDER_GOOGLE) lastGoogleUser?.photoUrl else null,
            providerId
        )
        lastGoogleUser = null
        user.providerData.map { it.providerId }.forEach {
            SessionStore.addLinkedProvider(context, it)
        }
        showWelcome = false
    }

    val linkPendingIfAny: suspend (FirebaseUser) -> FirebaseUser = { user ->
        val pending = pendingProviderLink
        if (pending == null) {
            user
        } else {
            val linked = FirebaseAuthManager.linkCredential(context, pending.credential)
            pendingProviderLink = null
            showLinkDialog = false
            linked
        }
    }

    val handleCollision: suspend (Throwable, String) -> Boolean = { error, providerId ->
        val collision = error as? FirebaseAuthUserCollisionException
        if (collision != null) {
            val credential = collision.updatedCredential
            val email = AuthPolicy.emailPrefill(collision.email)
            linkEmailPrefill = email
            linkMethods = if (email.isBlank()) {
                emptyList()
            } else {
                runCatching {
                    withContext(Dispatchers.IO) {
                        FirebaseAuthManager.signInMethods(context, email)
                    }
                }.getOrDefault(emptyList())
            }
            if (credential != null) {
                pendingProviderLink = PendingProviderLink(credential, providerId)
                showLinkDialog = true
            } else {
                android.util.Log.w(
                    "Auth",
                    "Collision without pending credential; showing sign-in guidance"
                )
                val msgRes = AuthPolicy.collisionMessageRes(linkMethods, email.isNotBlank())
                Toast.makeText(context, context.getString(msgRes), Toast.LENGTH_LONG).show()
            }
            true
        } else {
            false
        }
    }

    val googleClientId: () -> String = {
        // Saat plugin google-services aktif, Firebase menghasilkan default_web_client_id
        // dari google-services.json. Tanpa itu, pakai nilai fallback di strings.xml.
        val appCtx = context.applicationContext
        val generatedId = appCtx.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appCtx.packageName
        )
        if (generatedId != 0) appCtx.getString(generatedId)
        else appCtx.getString(R.string.google_web_client_id)
    }

    // Null berarti Credential Manager tidak tersedia/tidak punya akun.
    // Pembatalan oleh pengguna sengaja diteruskan supaya tidak membuka browser.
    val googleSignInOrNull: suspend () -> GoogleUser? = {
        try {
            GoogleAuth.signIn(context, googleClientId()).getOrThrow()
                .also { lastGoogleUser = it }
        } catch (e: GetCredentialCancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    val signInGoogle: suspend () -> FirebaseUser = {
        val google = googleSignInOrNull()
        if (google?.idToken != null) {
            FirebaseAuthManager.signInWithGoogle(context, google.idToken)
        } else {
            FirebaseAuthManager.signInWithGoogleBrowser(context as Activity)
        }
    }

    val linkGoogle: suspend () -> Unit = {
        val google = googleSignInOrNull()
        if (google?.idToken != null) {
            FirebaseAuthManager.linkGoogle(context, google.idToken)
        } else {
            FirebaseAuthManager.linkGoogleBrowser(context as Activity)
        }
    }

    val signInWithGoogle: () -> Unit = {
        if (!authBusy) {
            authBusy = true
            scope.launch {
                val result = runCatching { signInGoogle() }
                val error = result.exceptionOrNull()
                if (error != null) {
                    if (!handleCollision(error, PROVIDER_GOOGLE)) {
                        showAuthError(error, R.string.auth_google_failed)
                    }
                } else {
                    runCatching { linkPendingIfAny(result.getOrThrow()) }
                        .onSuccess { applySession(it, PROVIDER_GOOGLE) }
                        .onFailure { showAuthError(it, R.string.auth_google_failed) }
                }
                authBusy = false
            }
        }
    }

    val signInWithGitHub: () -> Unit = {
        if (!authBusy) {
            authBusy = true
            scope.launch {
                val result = runCatching {
                    FirebaseAuthManager.signInWithGitHub(context as Activity)
                }
                val error = result.exceptionOrNull()
                if (error != null) {
                    if (!handleCollision(error, PROVIDER_GITHUB)) {
                        showAuthError(error, R.string.auth_github_failed)
                    }
                } else {
                    runCatching { linkPendingIfAny(result.getOrThrow()) }
                        .onSuccess { applySession(it, PROVIDER_GITHUB) }
                        .onFailure { showAuthError(it, R.string.auth_github_failed) }
                }
                authBusy = false
            }
        }
    }

    val submitEmailAuth: (Boolean, String, String) -> Unit = { signUp, email, password ->
        if (!authBusy) {
            authBusy = true
            scope.launch {
                val result = runCatching {
                    if (signUp) {
                        FirebaseAuthManager.createUserWithEmail(context, email, password)
                    } else {
                        FirebaseAuthManager.signInWithEmail(context, email, password)
                    }
                }
                val error = result.exceptionOrNull()
                if (error != null) {
                    if (!handleCollision(error, PROVIDER_EMAIL)) {
                        Toast.makeText(
                            context,
                            firebaseErrorMessage(error),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    runCatching { linkPendingIfAny(result.getOrThrow()) }
                        .onSuccess { applySession(it, PROVIDER_EMAIL) }
                        .onFailure {
                            Toast.makeText(
                                context,
                                firebaseErrorMessage(it),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
                authBusy = false
            }
        }
    }

    val resetPassword: (String, (PasswordResetResult) -> Unit) -> Unit = { email, onResult ->
        if (!authBusy) {
            authBusy = true
            scope.launch {
                val language = LocaleHelper.firebaseLanguage(context)
                val outcome = runCatching {
                    when (PasswordResetNotifier.send(email, language)) {
                        PasswordResetNotifier.Status.ACCEPTED ->
                            // Cloud Function sudah mengirim email yang sesuai (terdaftar atau tidak).
                            Unit
                        PasswordResetNotifier.Status.UNAVAILABLE ->
                            // Fallback: pakai email bawaan Firebase bila server belum aktif.
                            FirebaseAuthManager.sendPasswordResetEmail(context, email, language)
                    }
                }.fold(
                    onSuccess = { PasswordResetResult.Sent },
                    onFailure = { error ->
                        // user-not-found/email-not-found sengaja dianggap sukses
                        // supaya keberadaan akun tidak bisa ditebak.
                        when (AuthErrorMapper.resetFailureKind(error)) {
                            ResetFailureKind.SENT -> PasswordResetResult.Sent
                            ResetFailureKind.INVALID_EMAIL -> PasswordResetResult.Error(
                                context.getString(R.string.auth_error_email)
                            )
                            ResetFailureKind.TOO_MANY_REQUESTS -> PasswordResetResult.Error(
                                context.getString(R.string.auth_error_too_many_requests)
                            )
                            ResetFailureKind.NETWORK -> PasswordResetResult.Error(
                                context.getString(R.string.auth_error_network)
                            )
                            ResetFailureKind.GENERIC -> PasswordResetResult.Error(
                                context.getString(R.string.reset_error_generic)
                            )
                        }
                    }
                )
                authBusy = false
                onResult(outcome)
            }
        }
    }

    val linkAccount: (String) -> Unit = { provider ->
        if (!authBusy) {
            authBusy = true
            if (provider == PROVIDER_GOOGLE) {
                scope.launch {
                    runCatching { linkGoogle() }
                        .fold(
                            onSuccess = {
                                SessionStore.addLinkedProvider(context, PROVIDER_GOOGLE)
                                showToast(AuthPolicy.linkedMessageRes(PROVIDER_GOOGLE))
                            },
                            onFailure = { showAuthError(it, R.string.auth_link_failed) }
                        )
                    authBusy = false
                }
            } else {
                scope.launch {
                    runCatching { FirebaseAuthManager.linkGitHub(context as Activity) }
                        .fold(
                            onSuccess = {
                                SessionStore.addLinkedProvider(context, PROVIDER_GITHUB)
                                showToast(AuthPolicy.linkedMessageRes(PROVIDER_GITHUB))
                            },
                            onFailure = { showAuthError(it, R.string.auth_link_failed) }
                        )
                    authBusy = false
                }
            }
        }
    }

    val unlinkProvider: (String) -> Unit = { provider ->
        if (!authBusy) {
            if (!AuthPolicy.canUnlink(SessionStore.linkedProviders(context).size)) {
                showToast(R.string.auth_unlink_last)
            } else {
                authBusy = true
                scope.launch {
                    runCatching { FirebaseAuthManager.unlink(context, provider) }
                        .fold(
                            onSuccess = {
                                SessionStore.removeLinkedProvider(context, provider)
                                showToast(AuthPolicy.unlinkedMessageRes(provider))
                            },
                            onFailure = { showAuthError(it, R.string.auth_unlink_failed) }
                        )
                    authBusy = false
                }
            }
        }
    }

    var driveProgress by remember { mutableStateOf<DriveProgressState?>(null) }
    var pendingDriveOperation by rememberSaveable { mutableStateOf<DriveOperation?>(null) }
    var driveJob by remember { mutableStateOf<Job?>(null) }
    var pendingRestore by remember { mutableStateOf<GoogleDriveBackup.BackupPreview?>(null) }

    val driveErrorMessage: (Throwable, Int) -> String = { error, fallbackRes ->
        when {
            error is GetCredentialCancellationException ->
                context.getString(R.string.drive_cancelled)
            error !is GoogleDriveBackup.DriveException &&
                error.message?.contains("cancel", ignoreCase = true) == true ->
                context.getString(R.string.drive_cancelled)
            error is IllegalStateException &&
                error.message?.let { it.contains("Google", true) || it.contains("tertaut", true) } == true ->
                context.getString(R.string.drive_not_google)
            error is GoogleDriveBackup.DriveException -> context.getString(
                when (error.problem) {
                    GoogleDriveBackup.Problem.AUTH -> R.string.drive_auth
                    GoogleDriveBackup.Problem.API -> R.string.drive_api
                    GoogleDriveBackup.Problem.NETWORK -> R.string.drive_network
                    GoogleDriveBackup.Problem.NOT_FOUND -> R.string.drive_not_found
                }
            )
            error is BackupManager.BackupException -> context.getString(
                when (error.problem) {
                    BackupManager.Problem.INVALID -> R.string.restore_invalid
                    BackupManager.Problem.TOO_NEW -> R.string.restore_too_new
                    BackupManager.Problem.SAVE_FAILED -> R.string.restore_failed
                }
            )
            else -> context.getString(fallbackRes)
        }
    }

    val runDriveAction: (DriveOperation, Boolean) -> Unit = { operation, requestConsent ->
        driveJob?.cancel()
        driveJob = scope.launch {
            driveProgress = DriveProgressState(
                operation = operation,
                phase = GoogleDriveBackup.Phase.AUTHENTICATING,
                percent = 0,
                bytes = 0L,
                totalBytes = 0L,
                indeterminate = true
            )

            val fallbackRes = when (operation) {
                DriveOperation.BACKUP -> R.string.backup_failed
                DriveOperation.RESTORE -> R.string.restore_failed
            }
            val result = runCatching {
                val token = FirebaseAuthManager.googleDriveAccessToken(
                    context as Activity,
                    requestConsent
                )
                when (operation) {
                    DriveOperation.BACKUP -> {
                        withContext(Dispatchers.IO) {
                            GoogleDriveBackup.backup(context, token) { p ->
                                withContext(Dispatchers.Main) {
                                    driveProgress = DriveProgressState(
                                        operation = operation,
                                        phase = p.phase,
                                        percent = p.percent,
                                        bytes = p.bytes,
                                        totalBytes = p.totalBytes,
                                        indeterminate = p.indeterminate
                                    )
                                }
                            }
                        }
                        context.getString(R.string.backup_saved)
                    }
                    DriveOperation.RESTORE -> {
                        pendingRestore = withContext(Dispatchers.IO) {
                            GoogleDriveBackup.preview(context, token) { p ->
                                withContext(Dispatchers.Main) {
                                    driveProgress = DriveProgressState(
                                        operation = operation,
                                        phase = p.phase,
                                        percent = p.percent,
                                        bytes = p.bytes,
                                        totalBytes = p.totalBytes,
                                        indeterminate = p.indeterminate
                                    )
                                }
                            }
                        }
                        ""
                    }
                }
            }

            val cancelled = result.exceptionOrNull() is CancellationException
            // Beri waktu animasi 100% terlihat sebelum dialog ditutup.
            if (result.isSuccess) runCatching { delay(200) }
            driveProgress = null
            driveJob = null
            if (cancelled) return@launch
            val message = result.fold(
                onSuccess = { it },
                onFailure = { driveErrorMessage(it, fallbackRes) }
            )
            if (message.isNotBlank()) Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    val requestDriveAction: (DriveOperation) -> Unit = { operation ->
        if (SessionStore.drivePermissionSeen(context)) {
            runDriveAction(operation, false)
        } else {
            pendingDriveOperation = operation
        }
    }

    val backupToDrive: () -> Unit = { requestDriveAction(DriveOperation.BACKUP) }
    val restoreFromDrive: () -> Unit = { requestDriveAction(DriveOperation.RESTORE) }

    val applyRestorePreview: () -> Unit = {
        val preview = pendingRestore
        if (preview != null) {
            driveJob?.cancel()
            driveJob = scope.launch {
                driveProgress = DriveProgressState(
                    operation = DriveOperation.RESTORE,
                    phase = GoogleDriveBackup.Phase.APPLYING,
                    percent = 100,
                    bytes = 0L,
                    totalBytes = 0L,
                    indeterminate = true
                )
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        GoogleDriveBackup.apply(context, preview.payload)
                    }
                }
                val cancelled = result.exceptionOrNull() is CancellationException
                driveProgress = null
                driveJob = null
                pendingRestore = null
                if (cancelled) return@launch
                val message = result.fold(
                    onSuccess = { count ->
                        vm.reloadAfterRestore()
                        context.resources.getQuantityString(
                            R.plurals.restore_success,
                            count,
                            count
                        )
                    },
                    onFailure = { driveErrorMessage(it, R.string.restore_failed) }
                )
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    var profilePhotoVersion by remember { mutableIntStateOf(0) }

    val applyProfilePhoto: (Uri) -> Unit = { uri ->
        scope.launch {
            runCatching { ProfilePhotoStore.save(context, uri) }
                .fold(
                    onSuccess = {
                        profilePhotoVersion++
                        showToast(R.string.profile_photo_saved)
                    },
                    onFailure = { error ->
                        val res = when ((error as? ProfilePhotoStore.ProblemException)?.problem) {
                            ProfilePhotoStore.Problem.TOO_LARGE -> R.string.profile_photo_too_large
                            ProfilePhotoStore.Problem.INVALID -> R.string.profile_photo_invalid
                            else -> R.string.profile_photo_failed
                        }
                        showToast(res)
                    }
                )
        }
    }

    val profilePhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) applyProfilePhoto(uri)
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) applyProfilePhoto(uri)
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val uri = pendingCameraUri
        if (granted && uri != null) {
            cameraLauncher.launch(uri)
        } else {
            pendingCameraUri = null
            if (!granted) showToast(R.string.permission_camera_denied)
        }
    }

    val launchCameraPhoto: () -> Unit = {
        val uri = runCatching { ProfilePhotoStore.createCameraUri(context) }.getOrNull()
        if (uri == null) {
            showToast(R.string.profile_photo_failed)
        } else {
            pendingCameraUri = uri
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                cameraLauncher.launch(uri)
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    val removeProfilePhoto: () -> Unit = {
        scope.launch {
            withContext(Dispatchers.IO) { ProfilePhotoStore.remove(context) }
            profilePhotoVersion++
            showToast(R.string.profile_photo_removed)
        }
    }

    LaunchedEffect(showWelcome) {
        if (showWelcome) return@LaunchedEffect
        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED &&
            !SessionStore.notificationPermissionExplained(context)
        ) {
            showNotificationRationale = true
        }
    }

    var updateInfo by remember { mutableStateOf<UpdateChecker.UpdateInfo?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    val checkForUpdate: (Boolean) -> Unit = { manual ->
        if (!checkingUpdate) {
            checkingUpdate = true
            scope.launch {
                val result = runCatching { UpdateChecker.check(context) }
                checkingUpdate = false
                result.onSuccess { info ->
                    if (info != null) {
                        updateInfo = info
                        val isNewUpdate = NotificationHistory.recordUpdate(
                            context,
                            info.versionCode,
                            context.getString(R.string.nh_update_title),
                            context.getString(R.string.nh_update_message, info.versionName),
                            info.versionName
                        )
                        if (isNewUpdate) UpdateNotifier.show(context, info.versionName)
                        vm.reloadNotifications()
                    } else if (manual) {
                        Toast.makeText(context, context.getString(R.string.update_latest), Toast.LENGTH_SHORT).show()
                    }
                }.onFailure {
                    if (manual) {
                        Toast.makeText(context, context.getString(R.string.update_check_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) { checkForUpdate(false) }

    var now by remember {
        mutableLongStateOf(System.currentTimeMillis())
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }

    var editorId by rememberSaveable {
        mutableLongStateOf(NONE)
    }
    var showCalendar by rememberSaveable {
        mutableStateOf(false)
    }
    var showArchive by rememberSaveable {
        mutableStateOf(false)
    }
    var showTrash by rememberSaveable {
        mutableStateOf(false)
    }
    var showSettings by rememberSaveable {
        mutableStateOf(false)
    }
    var showAbout by rememberSaveable {
        mutableStateOf(false)
    }
    var showStats by rememberSaveable {
        mutableStateOf(false)
    }
    var showNotif by rememberSaveable {
        mutableStateOf(false)
    }

    var shareDraft by rememberSaveable(stateSaver = sharedTaskSaver) {
        mutableStateOf<SharedTask?>(null)
    }
    var showAi by rememberSaveable { mutableStateOf(false) }
    var aiInput by rememberSaveable { mutableStateOf("") }
    var aiFile by rememberSaveable(stateSaver = aiFileSaver) {
        mutableStateOf<AiFile?>(null)
    }
    LaunchedEffect(vm.pendingShare) {
        vm.pendingShare?.let {
            shareDraft = it
            aiInput = it.raw
            aiFile = it.file
            showAi = true
            editorId = NONE
            vm.clearShare()
        }
    }

    val changeAccount: () -> Unit = {
        scope.launch {
            runCatching {
                FirebaseAuthManager.signOut(context)
                GoogleAuth.signOut(context)
            }
            SessionStore.signOut(context)
            authBusy = false
            showSettings = false
            showAbout = false
            showCalendar = false
            showArchive = false
            showTrash = false
            showStats = false
            showNotif = false
            showAi = false
            aiFile = null
            editorId = NONE
            showWelcome = true
        }
    }

    val settingsScroll = rememberScrollState()

    TugasKuTheme(themeMode = vm.themeMode, themeColor = vm.themeColor, fontId = vm.fontId) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Transparent
        ) {
            if (showWelcome) {
                Box(Modifier.fillMaxSize()) {
                    WelcomeFlow(
                        onSocial = { provider ->
                            when (provider) {
                                AuthProvider.GOOGLE -> signInWithGoogle()
                                AuthProvider.GITHUB -> signInWithGitHub()
                            }
                        },
                        onEmailAuth = submitEmailAuth,
                        onResetPassword = resetPassword,
                        onOpenDocument = { doc ->
                            legalStep = if (doc == LegalDocument.TERMS) 1 else 2
                        },
                        busy = authBusy,
                        emailPrefill = linkEmailPrefill,
                        requestEmailSignIn = emailSignInRequest
                    )
                    legalDocument?.let { doc ->
                        LegalDocumentScreen(
                            document = doc,
                            onBack = { legalStep = 0 }
                        )
                    }
                }
            } else {
            val screen = when {
                editorId != NONE -> 2
                showAbout -> 5
                showCalendar -> 1
                showArchive -> 3
                showTrash -> 9
                showSettings -> 4
                showStats -> 6
                showNotif -> 7
                showAi -> 8
                else -> 0
            }

            BackHandler(enabled = screen != 0) {
                when (screen) {
                    2 -> editorId = NONE
                    5 -> showAbout = false
                    1 -> showCalendar = false
                    3 -> showArchive = false
                    9 -> showTrash = false
                    4 -> showSettings = false
                    6 -> showStats = false
                    7 -> showNotif = false
                    8 -> {
                        showAi = false
                        aiFile = null
                    }
                }
            }

            updateInfo?.let { info ->
                UpdateDialog(info = info, onDismiss = { updateInfo = null })
            }

            // Menu bawah tampil di halaman utama (Tugas, Kalender, AI, Statistik, Pengaturan)
            val currentTab = when (screen) {
                0 -> TugasKuTab.TUGAS
                1 -> TugasKuTab.KALENDER
                8 -> TugasKuTab.AI
                6 -> TugasKuTab.STATS
                4 -> TugasKuTab.PENGATURAN
                else -> null
            }
            val profilePhotoPath = remember(profilePhotoVersion) {
                ProfilePhotoStore.currentPath(context).takeIf { ProfilePhotoStore.has(context) }
            }
            val googlePhotoUrl = SessionStore.photoUrl(context)?.takeIf { it.isNotBlank() }

            Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    val fromTab = bottomTabIndex(initialState)
                    val toTab = bottomTabIndex(targetState)
                    if (fromTab != null && toTab != null) {
                        // Navigasi navbar selalu slide, arahnya mengikuti urutan tab.
                        val forward = toTab >= fromTab
                        val dur = 300
                        if (forward) {
                            (slideInHorizontally(tween(dur)) { it } + fadeIn(tween(dur)))
                                .togetherWith(
                                    slideOutHorizontally(tween(dur)) { -it } + fadeOut(tween(dur))
                                )
                        } else {
                            (slideInHorizontally(tween(dur)) { -it } + fadeIn(tween(dur)))
                                .togetherWith(
                                    slideOutHorizontally(tween(dur)) { it } + fadeOut(tween(dur))
                                )
                        }
                    } else {
                        val forward = screenDepth(targetState) >= screenDepth(initialState)
                        val dur = 300
                        if (forward) {
                            (slideInHorizontally(tween(dur)) { it / 4 } + fadeIn(tween(dur)))
                                .togetherWith(
                                    slideOutHorizontally(tween(dur)) { -it / 4 } + fadeOut(tween(dur))
                                )
                        } else {
                            (slideInHorizontally(tween(dur)) { -it / 4 } + fadeIn(tween(dur)))
                                .togetherWith(
                                    slideOutHorizontally(tween(dur)) { it / 4 } + fadeOut(tween(dur))
                                )
                        }
                    }
                },
                label = "screen"
            ) { current ->

                when (current) {
                    2 -> {
                        key(shareDraft?.seq) {
                        TaskEditorScreen(
                            initialTitle = shareDraft?.title.orEmpty(),
                            initialNote = shareDraft?.note.orEmpty(),
                            existing = vm.tasks.find {
                                it.id == editorId
                            },
                            use24Hour = vm.use24Hour,
                            defaultReminders = vm.defaultReminders,
                            subjectColors = vm.subjectColors,
                            onSubjectColor = vm::setSubjectColor,
                            templates = BuiltInTemplates.all + vm.templates,
                            existingTags = vm.allTags,
                            onSaveTemplate = vm::saveTemplate,
                            onSave = {
                                vm.save(it)
                                editorId = NONE
                            },
                            onBack = {
                                editorId = NONE
                            }
                        )
                        }
                    }

                    8 -> {
                        key(aiInput, aiFile?.seq) {
                            AiChatScreen(
                                initialText = aiInput,
                                initialFile = aiFile,
                                use24Hour = vm.use24Hour,
                                defaultReminders = vm.defaultReminders,
                                onSave = { task ->
                                    vm.save(task)
                                    showAi = false
                                    aiInput = ""
                                    aiFile = null
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.ai_saved),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onBack = {
                                    showAi = false
                                    aiFile = null
                                }
                            )
                        }
                    }

                    3 -> {
                        ArchiveScreen(
                            archived = vm.archived,
                            use24Hour = vm.use24Hour,
                            now = now,
                            archiveDays = vm.archiveDays,
                            onUnarchive = vm::unarchive,
                            onMoveToTrash = vm::delete,
                            onRestore = vm::save,
                            onBack = { showArchive = false }
                        )
                    }

                    9 -> {
                        TrashScreen(
                            trash = vm.trash,
                            use24Hour = vm.use24Hour,
                            now = now,
                            onRestore = vm::restoreFromTrash,
                            onDeleteForever = vm::deleteForever,
                            onEmptyTrash = vm::emptyTrash,
                            onBack = { showTrash = false }
                        )
                    }

                    4 -> {
                        SettingsScreen(
                            accountName = SessionStore.name(context),
                            accountEmail = SessionStore.email(context),
                            profilePhotoPath = profilePhotoPath,
                            googlePhotoUrl = googlePhotoUrl,
                            onPickProfilePhoto = {
                                profilePhotoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onTakeProfilePhoto = launchCameraPhoto,
                            onRemoveProfilePhoto = removeProfilePhoto,
                            isGoogleAccount = SessionStore.isGoogle(context),
                            isEmailAccount = SessionStore.provider(context) == PROVIDER_EMAIL,
                            isFirebaseAccount = SessionStore.isFirebaseAccount(context),
                            linkedProviders = SessionStore.linkedProviders(context),
                            lastLoginAt = SessionStore.lastLoginAt(context),
                            loginCount = SessionStore.loginCount(context),
                            busy = authBusy,
                            onLinkGoogle = { linkAccount(PROVIDER_GOOGLE) },
                            onLinkGitHub = { linkAccount(PROVIDER_GITHUB) },
                            onUnlink = unlinkProvider,
                            onChangeAccount = changeAccount,
                            scrollState = settingsScroll,
                            currentLanguage = LocaleHelper.getSaved(
                                context
                            ),
                            onSelectLanguage = { code ->
                                LocaleHelper.setLanguage(context, code)
                            },
                            themeMode = vm.themeMode,
                            onThemeMode = vm::setThemeMode,
                            themeColor = vm.themeColor,
                            onThemeColor = vm::setThemeColor,
                            fontId = vm.fontId,
                            onFontId = vm::setFontId,
                            use24Hour = vm.use24Hour,
                            onUse24Hour = vm::setUse24Hour,
                            snoozeMinutes = vm.snoozeMinutes,
                            onSnoozeMinutes = vm::setSnoozeMinutes,
                            defaultReminders = vm.defaultReminders,
                            onDefaultReminders = vm::setDefaultReminders,
                            archiveDays = vm.archiveDays,
                            onArchiveDays = vm::setArchiveDays,
                            weekStartsSunday = vm.weekStartsSunday,
                            onWeekStartsSunday = vm::setWeekStartsSunday,
                            digestEnabled = vm.digestEnabled,
                            onDigestEnabled = vm::setDigestEnabled,
                            digestMinutes = vm.digestMinutes,
                            onDigestMinutes = vm::setDigestMinutes,
                            templates = vm.templates,
                            onDeleteTemplate = vm::deleteTemplate,

                            onBackup = backupToDrive,
                            onRestore = restoreFromDrive,

                            onAbout = {
                                showAbout = true
                            },
                            onBack = {
                                showSettings = false
                            }
                        )
                    }

                    1 -> {
                        CalendarScreen(
                            tasks = vm.tasks,
                            use24Hour = vm.use24Hour,
                            now = now,
                            weekStartsSunday = vm.weekStartsSunday,
                            subjectColors = vm.subjectColors,
                            onBack = {
                                showCalendar = false
                            },
                            onEdit = {
                                editorId = it.id
                            }
                        )
                    }

                    5 -> {
                        AboutScreen(
                            developerEmail = "gewol.dev@gmail.com",
                            use24Hour = vm.use24Hour,
                            onCheckUpdate = { checkForUpdate(true) },
                            checkingUpdate = checkingUpdate,
                            onBack = {
                                showAbout = false
                            }
                        )
                    }

                    6 -> {
                        StatsScreen(
                            tasks = vm.tasks + vm.archived,
                            now = now,
                            weekStartsSunday = vm.weekStartsSunday,
                            subjectColors = vm.subjectColors,
                            onBack = {
                                showStats = false
                            }
                        )
                    }

                    7 -> {
                        NotificationScreen(
                            records = vm.notifications,
                            tasks = vm.tasks,
                            use24Hour = vm.use24Hour,
                            now = now,
                            onBack = { showNotif = false },
                            onOpen = { record ->
                                vm.markNotificationRead(record.id)
                                when (record.type) {
                                    NOTIF_DEADLINE ->
                                        if (vm.tasks.any { it.id == record.taskId }) editorId = record.taskId
                                    NOTIF_UPDATE -> checkForUpdate(true)
                                    NOTIF_DIGEST -> showNotif = false
                                }
                            },
                            onMarkAllRead = vm::markAllNotificationsRead,
                            onDelete = vm::deleteNotification,
                            onClearAll = vm::clearNotifications
                        )
                    }

                    else -> {
                        TaskListScreen(
                            tasks = vm.tasks,
                            use24Hour = vm.use24Hour,
                            now = now,
                            accountName = SessionStore.name(context),
                            profilePhotoPath = profilePhotoPath,
                            googlePhotoUrl = googlePhotoUrl,
                            onOpenCalendar = {
                                showCalendar = true
                            },
                            onOpenArchive = {
                                showArchive = true
                            },
                            onOpenTrash = {
                                showTrash = true
                            },
                            unreadNotifCount = vm.unreadNotifCount,
                            onOpenNotifications = {
                                showNotif = true
                            },
                            onAdd = {
                                shareDraft = null
                                editorId = NEW
                            },
                            onEdit = {
                                editorId = it.id
                            },
                            onToggleDone = vm::toggleDone,
                            onUndoDone = vm::undoDone,
                            onDelete = vm::delete,
                            onArchive = vm::archive,
                            onRestore = vm::save,
                            onUpdateTask = vm::save,
                            subjectColors = vm.subjectColors,
                            sortByPriority = vm.sortByPriority,
                            onSortByPriority = vm::setSortByPriority
                        )
                    }
                }
            }
            }
            if (currentTab != null) {
                TugasKuBottomBar(
                    selected = currentTab,
                    onSelect = { tab ->
                        showCalendar = tab == TugasKuTab.KALENDER
                        showStats = tab == TugasKuTab.STATS
                        showSettings = tab == TugasKuTab.PENGATURAN
                        showAi = tab == TugasKuTab.AI
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            }
            }
        }

        if (showNotificationRationale) {
            AlertDialog(
                onDismissRequest = {
                    SessionStore.markNotificationPermissionExplained(context)
                    showNotificationRationale = false
                },
                title = { Text(context.getString(R.string.notification_permission_title)) },
                text = { Text(context.getString(R.string.notification_permission_message)) },
                confirmButton = {
                    TextButton(onClick = {
                        SessionStore.markNotificationPermissionExplained(context)
                        showNotificationRationale = false
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }) {
                        Text(context.getString(R.string.notification_permission_allow))
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        SessionStore.markNotificationPermissionExplained(context)
                        showNotificationRationale = false
                    }) {
                        Text(context.getString(R.string.notification_permission_later))
                    }
                }
            )
        }

        if (showLinkDialog) {
            val choices = AuthPolicy.linkChoices(linkMethods)
            val linkText = if (linkEmailPrefill.isBlank()) {
                context.getString(R.string.auth_link_text_generic)
            } else {
                context.getString(R.string.auth_link_text, linkEmailPrefill)
            }
            AlertDialog(
                onDismissRequest = {
                    showLinkDialog = false
                    pendingProviderLink = null
                },
                title = { Text(context.getString(R.string.auth_link_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(linkText)
                        if (choices.showGoogle) {
                            TextButton(onClick = {
                                showLinkDialog = false
                                signInWithGoogle()
                            }) {
                                Text(context.getString(R.string.auth_link_google))
                            }
                        }
                        if (choices.showEmail) {
                            TextButton(onClick = {
                                showLinkDialog = false
                                emailSignInRequest++
                            }) {
                                Text(context.getString(R.string.auth_link_email))
                            }
                        }
                        if (!choices.showGoogle && !choices.showEmail) {
                            Text(context.getString(R.string.auth_link_required))
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = {
                        showLinkDialog = false
                        pendingProviderLink = null
                    }) {
                        Text(context.getString(R.string.cancel))
                    }
                }
            )
        }

        pendingRestore?.let { preview ->
            val exportedAt = preview.modifiedTime
                ?.let { raw -> runCatching { formatDate(Instant.parse(raw).toEpochMilli()) }.getOrNull() }
                ?: context.getString(R.string.restore_time_unknown)
            val localTaskCount = TaskStore(context).load().size
            AlertDialog(
                onDismissRequest = { pendingRestore = null },
                title = { Text(context.getString(R.string.restore_preview_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            context.getString(
                                R.string.restore_preview_text,
                                exportedAt,
                                formatBackupBytes(preview.sizeBytes),
                                preview.payload.tasks.size,
                                preview.payload.photos.size
                            )
                        )
                        Text(context.getString(R.string.restore_preview_local, localTaskCount))
                        Text(
                            context.getString(R.string.restore_preview_policy),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingRestore = null
                        applyRestorePreview()
                    }) {
                        Text(
                            context.getString(R.string.restore_preview_confirm),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingRestore = null }) {
                        Text(context.getString(R.string.cancel))
                    }
                }
            )
        }

        pendingDriveOperation?.let { operation ->
            DrivePermissionDialog(
                onAllow = {
                    SessionStore.markDrivePermissionSeen(context)
                    pendingDriveOperation = null
                    runDriveAction(operation, true)
                },
                onDismiss = { pendingDriveOperation = null }
            )
        }

        driveProgress?.let { progress ->
            DriveProgressDialog(
                state = progress,
                onCancel = {
                    driveJob?.cancel()
                    driveJob = null
                    driveProgress = null
                }
            )
        }
    }
}
