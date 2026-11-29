package com.keihix.app.byok

import androidx.compose.ui.graphics.Color

/**
 * BYOK (Bring Your Own Key) ウィザードの構成情報。
 * アプリ固有のクラスに依存せず、外部アプリへ切り出し可能な疎結合データモデル。
 */
data class ByokWizardConfig(
    val providerName: String,
    val keyPortalName: String,
    val keyPortalUrl: String,
    val externalGuideUrl: String? = null,
    val keyPlaceholder: String = "AQ. / AIzaSy...",
    val fallbackNote: String? = null,
    val refundNote: String? = null
)

/**
 * BYOK ウィザードおよびダイアログで使用するテーマカラー定義。
 */
data class ByokThemeColors(
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val primary: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val error: Color
)

/**
 * API キーの接続テスト結果。
 */
sealed interface ByokVerificationResult {
    object Success : ByokVerificationResult
    data class Error(val message: String) : ByokVerificationResult
}
