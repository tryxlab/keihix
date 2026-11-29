package com.keihix.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keihix.app.byok.ByokApiKeyParser
import com.keihix.app.data.drive.GoogleAuthManager
import com.keihix.app.data.drive.GoogleAuthStatus
import com.keihix.app.data.preference.UserPreferencesRepository
import com.keihix.app.data.security.SecureKeyManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ApiKeyTestStatus {
    object Idle : ApiKeyTestStatus
    object Testing : ApiKeyTestStatus
    object Success : ApiKeyTestStatus
    data class Error(val message: String) : ApiKeyTestStatus
}

data class SettingsUiState(
    val currentApiKeyInput: String = "",
    val maskedApiKey: String = "",
    val hasApiKey: Boolean = false,
    val testStatus: ApiKeyTestStatus = ApiKeyTestStatus.Idle,
    val isPasswordVisible: Boolean = false,
    val googleAuthStatus: GoogleAuthStatus = GoogleAuthStatus.NotConnected,
    val targetYear: Int = 2026,
    val showKiteiDialog: Boolean = false,
    val awaitingKeyFromPortal: Boolean = false,
    val detectedClipboardKey: String? = null,
    val inputHint: String? = null
)

class SettingsViewModel(
    private val secureKeyManager: SecureKeyManager,
    private val preferencesRepository: UserPreferencesRepository,
    private val googleAuthManager: GoogleAuthManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refreshState()
        // GoogleAuthManager の状態を監視
        viewModelScope.launch {
            googleAuthManager.authStatus.collect { authStatus ->
                _uiState.update { it.copy(googleAuthStatus = authStatus) }
            }
        }
    }

    fun refreshState() {
        val hasKey = secureKeyManager.hasApiKey()
        val masked = secureKeyManager.getMaskedApiKey()
        _uiState.update {
            it.copy(
                hasApiKey = hasKey,
                maskedApiKey = masked,
                currentApiKeyInput = if (hasKey) "" else it.currentApiKeyInput,
                targetYear = preferencesRepository.targetYear.value,
                googleAuthStatus = googleAuthManager.authStatus.value
            )
        }
    }

    fun onApiKeyInputChange(newValue: String) {
        _uiState.update {
            it.copy(
                currentApiKeyInput = newValue,
                testStatus = ApiKeyTestStatus.Idle,
                inputHint = null
            )
        }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun markAwaitingKeyFromPortal() {
        _uiState.update { it.copy(awaitingKeyFromPortal = true) }
    }

    fun onReturnedFromPortal(clipboardText: String?) {
        if (!_uiState.value.awaitingKeyFromPortal) return
        _uiState.update { it.copy(awaitingKeyFromPortal = false) }

        val candidate = ByokApiKeyParser.extractCandidateFromClipboard(clipboardText) ?: return
        val existingKey = secureKeyManager.getGeminiApiKey()
        if (candidate == existingKey) return

        _uiState.update {
            it.copy(
                detectedClipboardKey = candidate,
                testStatus = ApiKeyTestStatus.Idle,
                inputHint = null
            )
        }
    }

    fun dismissDetectedClipboardKey() {
        _uiState.update {
            it.copy(
                detectedClipboardKey = null,
                testStatus = if (it.testStatus is ApiKeyTestStatus.Error) ApiKeyTestStatus.Idle else it.testStatus
            )
        }
    }

    fun confirmDetectedClipboardKey() {
        val candidate = _uiState.value.detectedClipboardKey ?: return
        verifyAndSaveKey(
            keyToTest = candidate,
            saveOnSuccess = true,
            clearDetectedOnSuccess = true
        )
    }

    fun pasteAndTestFromClipboard(clipboardText: String?) {
        if (clipboardText.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    testStatus = ApiKeyTestStatus.Error("クリップボードが空です。先に API キーをコピーしてください"),
                    inputHint = null
                )
            }
            return
        }

        when (val diagnosis = ByokApiKeyParser.diagnoseInput(clipboardText)) {
            is ByokApiKeyParser.KeyInputDiagnosis.Invalid -> {
                _uiState.update {
                    it.copy(
                        testStatus = ApiKeyTestStatus.Error(diagnosis.message),
                        inputHint = null
                    )
                }
            }
            is ByokApiKeyParser.KeyInputDiagnosis.Warning -> {
                _uiState.update {
                    it.copy(
                        currentApiKeyInput = diagnosis.sanitizedKey,
                        inputHint = diagnosis.hint
                    )
                }
                verifyAndSaveKey(
                    keyToTest = diagnosis.sanitizedKey,
                    saveOnSuccess = true,
                    clearDetectedOnSuccess = false
                )
            }
            is ByokApiKeyParser.KeyInputDiagnosis.ValidCandidate -> {
                _uiState.update {
                    it.copy(
                        currentApiKeyInput = diagnosis.sanitizedKey,
                        inputHint = null
                    )
                }
                verifyAndSaveKey(
                    keyToTest = diagnosis.sanitizedKey,
                    saveOnSuccess = true,
                    clearDetectedOnSuccess = false
                )
            }
        }
    }

    fun testAndSaveApiKey() {
        val rawInput = _uiState.value.currentApiKeyInput
        if (rawInput.isBlank()) {
            val savedKey = secureKeyManager.getGeminiApiKey().orEmpty()
            if (savedKey.isBlank()) {
                _uiState.update {
                    it.copy(
                        testStatus = ApiKeyTestStatus.Error("APIキーを入力してください"),
                        inputHint = null
                    )
                }
                return
            }
            verifyAndSaveKey(
                keyToTest = savedKey,
                saveOnSuccess = false,
                clearDetectedOnSuccess = false
            )
            return
        }

        when (val diagnosis = ByokApiKeyParser.diagnoseInput(rawInput)) {
            is ByokApiKeyParser.KeyInputDiagnosis.Invalid -> {
                _uiState.update {
                    it.copy(
                        testStatus = ApiKeyTestStatus.Error(diagnosis.message),
                        inputHint = null
                    )
                }
            }
            is ByokApiKeyParser.KeyInputDiagnosis.Warning -> {
                _uiState.update { it.copy(inputHint = diagnosis.hint) }
                verifyAndSaveKey(
                    keyToTest = diagnosis.sanitizedKey,
                    saveOnSuccess = true,
                    clearDetectedOnSuccess = false
                )
            }
            is ByokApiKeyParser.KeyInputDiagnosis.ValidCandidate -> {
                _uiState.update { it.copy(inputHint = null) }
                verifyAndSaveKey(
                    keyToTest = diagnosis.sanitizedKey,
                    saveOnSuccess = true,
                    clearDetectedOnSuccess = false
                )
            }
        }
    }

    private fun verifyAndSaveKey(
        keyToTest: String,
        saveOnSuccess: Boolean,
        clearDetectedOnSuccess: Boolean
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(testStatus = ApiKeyTestStatus.Testing) }
            val result = secureKeyManager.testConnection(keyToTest)
            when (result) {
                is SecureKeyManager.ConnectionTestResult.Success -> {
                    if (saveOnSuccess) {
                        secureKeyManager.saveGeminiApiKey(keyToTest)
                    }
                    _uiState.update {
                        it.copy(
                            testStatus = ApiKeyTestStatus.Success,
                            hasApiKey = true,
                            maskedApiKey = secureKeyManager.getMaskedApiKey(),
                            currentApiKeyInput = "",
                            inputHint = null,
                            detectedClipboardKey = if (clearDetectedOnSuccess) null else it.detectedClipboardKey
                        )
                    }
                }
                is SecureKeyManager.ConnectionTestResult.Error -> {
                    _uiState.update { it.copy(testStatus = ApiKeyTestStatus.Error(result.message)) }
                }
            }
        }
    }

    fun clearApiKey() {
        secureKeyManager.clearApiKey()
        _uiState.update {
            it.copy(
                hasApiKey = false,
                maskedApiKey = "未設定",
                currentApiKeyInput = "",
                testStatus = ApiKeyTestStatus.Idle,
                inputHint = null
            )
        }
    }

    fun onGoogleAccountSelected(accountName: String) {
        googleAuthManager.setSelectedAccountName(accountName)
    }

    fun signOutGoogle() {
        googleAuthManager.signOut()
    }

    fun getGoogleSignInIntent() = googleAuthManager.createSignInIntent()

    fun showKiteiDialog() {
        _uiState.update { it.copy(showKiteiDialog = true) }
    }

    fun hideKiteiDialog() {
        _uiState.update { it.copy(showKiteiDialog = false) }
    }
}
