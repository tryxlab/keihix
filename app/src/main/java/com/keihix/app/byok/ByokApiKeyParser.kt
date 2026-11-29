package com.keihix.app.byok

/**
 * BYOK 向けの API キー文字列サニタイズ、クリップボード抽出、診断を行う純粋 Kotlin ユーティリティ。
 */
object ByokApiKeyParser {

    private val GEMINI_KEY_REGEX =
        Regex("(AIza[0-9A-Za-z_-]{30,50}|AQ\\.[0-9A-Za-z._-]{19,200}[0-9A-Za-z_-])")
    private val STRICT_GEMINI_KEY_REGEX =
        Regex("^(AIza[0-9A-Za-z_-]{30,50}|AQ\\.[0-9A-Za-z._-]{19,200}[0-9A-Za-z_-])$")
    private val SURROUNDING_QUOTES = charArrayOf('"', '\'', '`')

    sealed interface KeyInputDiagnosis {
        data class ValidCandidate(val sanitizedKey: String) : KeyInputDiagnosis
        data class Warning(val sanitizedKey: String, val hint: String) : KeyInputDiagnosis
        data class Invalid(val message: String) : KeyInputDiagnosis
    }

    /**
     * 前後の空白・改行および囲み引用符を除去する。
     */
    fun sanitize(raw: String): String {
        var current = raw.trim()
        while (current.length >= 2 &&
            current.first() in SURROUNDING_QUOTES &&
            current.last() == current.first()
        ) {
            current = current.substring(1, current.length - 1).trim()
        }
        return current
    }

    /**
     * クリップボード等の文字列から Gemini API キー候補 (AIza...) を抽出する。
     */
    fun extractCandidateFromClipboard(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val sanitized = sanitize(raw)
        if (STRICT_GEMINI_KEY_REGEX.matches(sanitized)) {
            return sanitized
        }
        return GEMINI_KEY_REGEX.find(sanitized)?.groupValues?.getOrNull(1)
    }

    /**
     * 画面表示用に API キーをマスクする。
     */
    fun maskKey(key: String): String {
        val sanitized = sanitize(key)
        return if (sanitized.length >= 12) {
            "${sanitized.take(6)}...${sanitized.takeLast(4)}"
        } else {
            "••••••••"
        }
    }

    /**
     * 入力された文字列を診断し、サニタイズ済みキーまたは具体的なエラー・注意メッセージを返す。
     */
    fun diagnoseInput(raw: String): KeyInputDiagnosis {
        val sanitized = sanitize(raw)
        if (sanitized.isEmpty()) {
            return KeyInputDiagnosis.Invalid("APIキーを入力してください")
        }

        if (STRICT_GEMINI_KEY_REGEX.matches(sanitized)) {
            return KeyInputDiagnosis.ValidCandidate(sanitized)
        }

        // URL や余分なテキストに API キーが埋め込まれている場合は自動抽出を試みる
        val extracted = extractCandidateFromClipboard(sanitized)
        if (extracted != null) {
            return KeyInputDiagnosis.ValidCandidate(extracted)
        }

        if (sanitized.startsWith("http://", ignoreCase = true) ||
            sanitized.startsWith("https://", ignoreCase = true)
        ) {
            return KeyInputDiagnosis.Invalid(
                "URL が貼り付けられています。Google AI Studio で作成した API キー（AQ. / AIza...）をコピーしてください"
            )
        }

        if (sanitized.any { it.isWhitespace() }) {
            return KeyInputDiagnosis.Invalid(
                "APIキー以外の文章が含まれています。キー文字列のみをコピーしてください"
            )
        }

        if (sanitized.length < 20) {
            return KeyInputDiagnosis.Invalid(
                "入力が短すぎます。コピーが途中で切れていないか確認してください"
            )
        }

        return KeyInputDiagnosis.Warning(
            sanitizedKey = sanitized,
            hint = "標準の Gemini API キー形式（AQ. / AIza...）と異なりますが、このまま接続テストを実行します"
        )
    }
}
