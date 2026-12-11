package io.github.swopnil.birthmark.feature.update

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.swopnil.birthmark.core.data.SettingsRepository
import io.github.swopnil.birthmark.core.update.AppUpdater
import io.github.swopnil.birthmark.core.update.AvailableUpdate
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class UpdateUiState(
    val visible: Boolean = false,
    val checking: Boolean = false,
    val checked: Boolean = false,
    val update: AvailableUpdate? = null,
    val downloading: Boolean = false,
    val progress: Float? = null,
    val downloadedFile: File? = null,
    val installBlocked: Boolean = false,
    val error: String? = null,
)

class UpdateViewModel(
    private val updater: AppUpdater,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(UpdateUiState())
    val uiState = _uiState.asStateFlow()

    init {
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(manual: Boolean) {
        val state = _uiState.value
        if (state.downloading) return
        if (state.checking) {
            if (manual) {
                _uiState.update { it.copy(visible = true) }
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    visible = manual || it.visible,
                    checking = true,
                    checked = false,
                    update = null,
                    error = null,
                    downloadedFile = null,
                    installBlocked = false,
                    progress = null,
                )
            }
            runCatching { updater.checkForUpdate() }
                .onSuccess { update ->
                    val ignoredVersion = settingsRepository.settings
                        .first()
                        .ignoredUpdateVersion
                    _uiState.update {
                        it.copy(
                            visible = manual || (update != null && update.versionName != ignoredVersion),
                            checking = false,
                            checked = true,
                            update = update,
                            error = null,
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            visible = manual,
                            checking = false,
                            checked = true,
                            error = if (manual) {
                                "Couldn't check for updates. Check your connection and try again."
                            } else {
                                null
                            },
                        )
                    }
                }
        }
    }

    fun dismiss() {
        val version = _uiState.value.update?.versionName
        _uiState.update { it.copy(visible = false) }
        if (version != null) {
            viewModelScope.launch {
                settingsRepository.setIgnoredUpdateVersion(version)
            }
        }
    }

    fun downloadUpdate() {
        val update = _uiState.value.update ?: return
        if (_uiState.value.downloading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloading = true,
                    progress = null,
                    downloadedFile = null,
                    installBlocked = false,
                    error = null,
                )
            }
            runCatching {
                updater.downloadApk(update) { progress ->
                    _uiState.update { it.copy(progress = progress) }
                }
            }.onSuccess { file ->
                val blocked = !updater.canInstallPackages()
                _uiState.update {
                    it.copy(
                        downloading = false,
                        progress = 1f,
                        downloadedFile = file,
                        installBlocked = blocked,
                    )
                }
                if (!blocked) {
                    updater.installApk(file)
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        downloading = false,
                        progress = null,
                        error = "The update download failed. Please try again.",
                    )
                }
            }
        }
    }

    fun installDownloaded() {
        val file = _uiState.value.downloadedFile ?: return
        if (!updater.canInstallPackages()) {
            _uiState.update { it.copy(installBlocked = true) }
            updater.openUnknownSourcesSettings()
            return
        }
        _uiState.update { it.copy(installBlocked = false) }
        updater.installApk(file)
    }

    fun refreshInstallPermission() {
        if (_uiState.value.downloadedFile == null) return
        val blocked = !updater.canInstallPackages()
        if (blocked != _uiState.value.installBlocked) {
            _uiState.update { it.copy(installBlocked = blocked) }
        }
    }
}
