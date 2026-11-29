package com.keihix.app.ui.screens.settings

import android.accounts.AccountManager
import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.keihix.app.byok.ByokApiKeyParser
import com.keihix.app.byok.ByokBrowserLauncher
import com.keihix.app.byok.ByokClipboardDetectedDialog
import com.keihix.app.byok.ByokSetupWizardDialog
import com.keihix.app.byok.ByokThemeColors
import com.keihix.app.byok.ByokWizardConfig
import com.keihix.app.data.drive.GoogleAuthStatus
import kotlinx.coroutines.delay
import com.keihix.app.ui.screens.disclaimer.KiteiPreviewDialog
import com.keihix.app.ui.theme.DarkBackground
import com.keihix.app.ui.theme.DarkBorder
import com.keihix.app.ui.theme.DarkSurface
import com.keihix.app.ui.theme.DarkSurfaceVariant
import com.keihix.app.ui.theme.ErrorRed
import com.keihix.app.ui.theme.PrimaryEmerald
import com.keihix.app.ui.theme.PrimaryEmeraldContainer
import com.keihix.app.ui.theme.PrimaryEmeraldLight
import com.keihix.app.ui.theme.SecondaryTeal
import com.keihix.app.ui.theme.SecondaryTealContainer
import com.keihix.app.ui.theme.SuccessGreen
import com.keihix.app.ui.theme.TextMuted
import com.keihix.app.ui.theme.TextPrimary
import com.keihix.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val windowInfo = LocalWindowInfo.current
    var leftWindowForPortal by remember { mutableStateOf(false) }
    var showApiKeyHelpDialog by remember { mutableStateOf(false) }
    var showSetupWizardDialog by remember { mutableStateOf(false) }

    val byokConfig = remember {
        ByokWizardConfig(
            providerName = "Gemini API",
            keyPortalName = "Google AI Studio",
            keyPortalUrl = "https://aistudio.google.com/apikey",
            keyPlaceholder = "AQ. / AIzaSy...",
            fallbackNote = "※ キーなしでも Google Drive 連携が完了していれば、「手入力で進む」から証憑保存・CSV記録・収支集計はすべて利用できます。"
        )
    }

    val byokThemeColors = remember {
        ByokThemeColors(
            surface = DarkSurface,
            surfaceVariant = DarkSurfaceVariant,
            border = DarkBorder,
            primary = PrimaryEmerald,
            accent = SecondaryTeal,
            textPrimary = TextPrimary,
            textSecondary = TextSecondary,
            textMuted = TextMuted,
            success = SuccessGreen,
            error = ErrorRed
        )
    }

    fun launchAiStudioPortal() {
        viewModel.markAwaitingKeyFromPortal()
        ByokBrowserLauncher.openKeyPortal(
            context = context,
            url = byokConfig.keyPortalUrl,
            toolbarColorArgb = DarkSurface.toArgb()
        )
    }

    // Android 10+ では Window Focus 獲得後でないとクリップボードを読めないため、
    // フォーカス喪失→復帰のタイミングを待って 1 回だけチェックする
    LaunchedEffect(windowInfo.isWindowFocused, uiState.awaitingKeyFromPortal) {
        if (!uiState.awaitingKeyFromPortal) {
            leftWindowForPortal = false
            return@LaunchedEffect
        }
        if (!windowInfo.isWindowFocused) {
            leftWindowForPortal = true
        } else if (leftWindowForPortal) {
            delay(200)
            leftWindowForPortal = false
            val clipboardText = ByokBrowserLauncher.readClipboardText(context)
            viewModel.onReturnedFromPortal(clipboardText)
        }
    }

    // Android システムの「戻る」ジェスチャー / キーにも対応
    BackHandler {
        onNavigateBack()
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val accountName = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!accountName.isNullOrBlank()) {
                viewModel.onGoogleAccountSelected(accountName)
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DarkBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "戻る",
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "設定・API連携",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Section 1: Google Drive 連携（必須）
                SettingsSection(title = "1. Google Drive 連携（必須）") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(DarkSurface)
                            .border(1.dp, DarkBorder, RoundedCornerShape(16.dp))
                            .padding(18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = SecondaryTeal,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Google アカウント",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                when (val auth = uiState.googleAuthStatus) {
                                    is GoogleAuthStatus.Connected -> {
                                        Text(
                                            text = auth.email,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    is GoogleAuthStatus.NotConnected -> {
                                        Text(
                                            text = "未連携（タップして連携）",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted,
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                    is GoogleAuthStatus.Connecting -> {
                                        Text(
                                            text = "接続中...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                    is GoogleAuthStatus.Error -> {
                                        Text(
                                            text = "エラー: ${auth.message}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ErrorRed
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // 連携・解除ボタン
                        when (uiState.googleAuthStatus) {
                            is GoogleAuthStatus.Connected -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(SuccessGreen)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("正常接続中", color = SuccessGreen, fontSize = 13.sp)
                                    }

                                    TextButton(onClick = { viewModel.signOutGoogle() }) {
                                        Text("連携解除", color = ErrorRed, fontSize = 13.sp)
                                    }
                                }
                            }
                            else -> {
                                Button(
                                    onClick = {
                                        val intent = viewModel.getGoogleSignInIntent()
                                        googleSignInLauncher.launch(intent)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SecondaryTeal,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Google アカウントを連携")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "保存先フォルダ: 確定申告_${uiState.targetYear}/",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Permission Scope Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SecondaryTealContainer)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CloudDone, contentDescription = null, tint = SecondaryTeal, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "drive.file 最小権限 (KeihiX作成ファイルのみ)",
                                    color = SecondaryTeal,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Section 2: Gemini API 設定（BYOK・AI自動読取）
                SettingsSection(title = "2. Gemini API 設定（BYOK・AI自動読取）") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(DarkSurface)
                            .border(1.dp, DarkBorder, RoundedCornerShape(16.dp))
                            .padding(18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = null,
                                tint = PrimaryEmeraldLight,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Gemini API キー",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (uiState.hasApiKey) {
                                TextButton(onClick = { viewModel.clearApiKey() }) {
                                    Text("削除", color = ErrorRed, fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (!uiState.hasApiKey) {
                            Button(
                                onClick = { showSetupWizardDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryEmerald,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("かんたん取得ウィザード（無料・約2分）")
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        if (uiState.hasApiKey && uiState.currentApiKeyInput.isEmpty()) {
                            Text(
                                text = "登録済み: ${uiState.maskedApiKey}",
                                color = PrimaryEmeraldLight,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "キーを変更する場合は、以下に新しいAPIキーを入力してください。",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        OutlinedTextField(
                            value = uiState.currentApiKeyInput,
                            onValueChange = { viewModel.onApiKeyInputChange(it) },
                            placeholder = { Text("AQ. または AIzaSy... (APIキーを入力)", color = TextMuted) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = if (uiState.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { viewModel.togglePasswordVisibility() }) {
                                    Icon(
                                        imageVector = if (uiState.isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = null,
                                        tint = TextSecondary
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryEmerald,
                                unfocusedBorderColor = DarkBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedContainerColor = DarkSurfaceVariant,
                                unfocusedContainerColor = DarkSurfaceVariant
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                focusManager.clearFocus()
                                viewModel.testAndSaveApiKey()
                            })
                        )

                        if (!uiState.inputHint.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = uiState.inputHint ?: "",
                                color = SecondaryTeal,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    viewModel.testAndSaveApiKey()
                                },
                                enabled = uiState.testStatus !is ApiKeyTestStatus.Testing,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryEmerald,
                                    contentColor = Color.White
                                )
                            ) {
                                if (uiState.testStatus is ApiKeyTestStatus.Testing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("接続テスト")
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // Model Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PrimaryEmeraldContainer)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Gemini 3.1 Flash-Lite",
                                    color = PrimaryEmeraldLight,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                val clipboardText = ByokBrowserLauncher.readClipboardText(context)
                                viewModel.pasteAndTestFromClipboard(clipboardText)
                            },
                            enabled = uiState.testStatus !is ApiKeyTestStatus.Testing,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = null,
                                tint = PrimaryEmeraldLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "クリップボードから貼付＆テスト",
                                color = PrimaryEmeraldLight,
                                fontSize = 13.sp
                            )
                        }

                        // Test Status Result
                        when (val status = uiState.testStatus) {
                            is ApiKeyTestStatus.Success -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("接続成功: APIキーは暗号化領域に保存されました", color = SuccessGreen, fontSize = 12.sp)
                                }
                            }
                            is ApiKeyTestStatus.Error -> {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("エラー: ${status.message}", color = ErrorRed, fontSize = 12.sp)
                            }
                            else -> Unit
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = DarkBorder)
                        Spacer(modifier = Modifier.height(10.dp))

                        if (uiState.hasApiKey) {
                            OutlinedButton(
                                onClick = { showSetupWizardDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = PrimaryEmeraldLight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "かんたん取得ウィザード（無料・約2分）",
                                    color = PrimaryEmeraldLight,
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        OutlinedButton(
                            onClick = { launchAiStudioPortal() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = null,
                                tint = SecondaryTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Google AI Studio でキーを取得（無料）",
                                color = SecondaryTeal,
                                fontSize = 13.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        TextButton(
                            onClick = { showApiKeyHelpDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.HelpOutline,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "キーを入れられない・お困りの方はこちら",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Section 3: 事務処理規程
                SettingsSection(title = "3. 電帳法・事務処理規程") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(DarkSurface)
                            .border(1.dp, PrimaryEmeraldLight.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .clickable { viewModel.showKiteiDialog() }
                            .padding(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = PrimaryEmeraldLight,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "事務処理規程（国税庁ひな形備付）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "電子取引データの訂正及び削除の防止に関する規程を確認",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = TextSecondary
                            )
                        }
                    }
                }

                // Section 4: ゼロ・インフラのプライバシー原則
                SettingsSection(title = "4. セキュリティとプライバシー") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(DarkSurface)
                            .border(1.dp, DarkBorder, RoundedCornerShape(16.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "・開発者サーバー不保持: 領収書データやAPIキーは開発者側のサーバーに一切送信・保存されません。",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "・BYOK方式: あなた自身の Google AI Studio APIキーを用いて直接 Google サーバーと通信します。",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "・Drive直接保存: 解析データと画像は、あなたの Google Drive 内にのみ暗号化通信で直接保存されます。",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        if (uiState.showKiteiDialog) {
            KiteiPreviewDialog(onDismiss = { viewModel.hideKiteiDialog() })
        }

        if (showApiKeyHelpDialog) {
            ApiKeyHelpDialog(
                onDismiss = { showApiKeyHelpDialog = false },
                onOpenAiStudio = {
                    showApiKeyHelpDialog = false
                    launchAiStudioPortal()
                }
            )
        }

        if (showSetupWizardDialog) {
            ByokSetupWizardDialog(
                config = byokConfig,
                colors = byokThemeColors,
                onDismiss = { showSetupWizardDialog = false },
                onLaunchPortal = {
                    showSetupWizardDialog = false
                    launchAiStudioPortal()
                }
            )
        }

        val detectedKey = uiState.detectedClipboardKey
        if (detectedKey != null) {
            ByokClipboardDetectedDialog(
                maskedKey = ByokApiKeyParser.maskKey(detectedKey),
                isTesting = uiState.testStatus is ApiKeyTestStatus.Testing,
                errorMessage = (uiState.testStatus as? ApiKeyTestStatus.Error)?.message,
                colors = byokThemeColors,
                onConfirm = { viewModel.confirmDetectedClipboardKey() },
                onDismiss = { viewModel.dismissDetectedClipboardKey() }
            )
        }
    }
}

@Composable
private fun ApiKeyHelpDialog(
    onDismiss: () -> Unit,
    onOpenAiStudio: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(16.dp),
        title = {
            Text(
                text = "Gemini API キー設定ガイド",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "■ 最短取得手順（無料・約2分）\n1. 下のボタンから Google AI Studio を開く\n2. 個人の Google アカウントでログイン\n3.「Create API key」で生成された「AQ.... / AIzaSy...」をコピーして設定欄へ貼り付け",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )
                Text(
                    text = "■ どうしても設定できない主な原因\n・会社や学校のアカウント（Google Workspace）は管理者制限で発行できないことがあります。個人の @gmail.com アカウントでお試しください。\n・コピー時に前後の空白が入るとエラーになります。\n・接続テストで 503 混雑エラーが出た場合は数分おいて再試行してください。",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )
                Text(
                    text = "■ キーなしでも使える機能\nGoogle Drive 連携だけ完了していれば、API キーが未設定でも「手入力で進む」から以下はすべて使えます。\n・証憑画像/PDFの電帳法ファイル名での Drive 保存\n・transaction_log.csv への台帳記録\n・収支サマリ、科目別集計、CSV 共有",
                    style = MaterialTheme.typography.bodySmall,
                    color = PrimaryEmeraldLight,
                    lineHeight = 18.sp
                )
                Text(
                    text = "■ 返金について\nPlay ストアからご購入いただいた方で、環境に合わずどうしてもご利用いただけない場合は、Google Play の標準返金ポリシーに沿って購入履歴から返金申請が可能です。",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    lineHeight = 18.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onOpenAiStudio) {
                Text("AI Studio を開く", color = SecondaryTeal)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("閉じる", color = TextPrimary)
            }
        }
    )
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = TextSecondary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        content()
    }
}
