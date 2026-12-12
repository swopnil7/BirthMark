package io.github.swopnil.birthmark.feature.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.swopnil.birthmark.BuildConfig

@Composable
fun UpdateDialog(
    state: UpdateUiState,
    onDismiss: () -> Unit,
    onCheckAgain: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    if (!state.visible) return

    val update = state.update
    val downloading = state.downloading
    val ready = state.downloadedFile != null
    val progress = state.progress
    val title = when {
        state.checking -> "Checking for updates"
        state.error != null && update != null -> "Download failed"
        state.error != null -> "Update check failed"
        ready -> "Update ready"
        downloading -> "Downloading update"
        update != null -> "Update available"
        else -> "You're up to date"
    }

    AlertDialog(
        onDismissRequest = {
            if (!downloading) onDismiss()
        },
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    state.checking -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp,
                        )
                    }

                    state.error != null -> {
                        Text(state.error)
                    }

                    ready -> {
                        Text(
                            text = "BirthMark ${update?.versionName.orEmpty()} has been downloaded.",
                        )
                        if (state.installBlocked) {
                            Text(
                                text = "Android needs permission to install apps from " +
                                    "BirthMark. Allow it in the next screen, then come back " +
                                    "and install the update.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    downloading -> {
                        Text("BirthMark ${update?.versionName.orEmpty()}")
                        if (progress == null) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        } else {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    update != null -> {
                        Text(
                            text = "A newer version of BirthMark is ready.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "Version ${update.versionName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (update.releaseNotes.isNotBlank()) {
                            Text(
                                text = update.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    else -> {
                        Text(
                            text = "BirthMark ${BuildConfig.VERSION_NAME} is the latest version.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            val label = updateDialogButtonLabels(state).confirmLabel
            if (label != null) {
                val action: () -> Unit = when {
                    state.error != null -> {
                        if (update != null && !ready) onDownload else onCheckAgain
                    }

                    ready -> onInstall
                    update != null -> onDownload
                    else -> onDismiss
                }
                TextButton(onClick = action) {
                    Text(label)
                }
            }
        },
        dismissButton = {
            val label = updateDialogButtonLabels(state).dismissLabel
            if (label != null) {
                TextButton(onClick = onDismiss) {
                    Text(label)
                }
            }
        },
    )
}

internal data class UpdateDialogButtonLabels(
    val confirmLabel: String?,
    val dismissLabel: String?,
)

/**
 * Button labels for each dialog state. The "up to date" state gets a single
 * "Close" confirm button and no dismiss button — previously both buttons
 * rendered as "Close".
 */
internal fun updateDialogButtonLabels(state: UpdateUiState): UpdateDialogButtonLabels {
    val ready = state.downloadedFile != null
    val confirmLabel = when {
        state.checking || state.downloading -> null
        state.error != null -> "Try again"
        ready -> if (state.installBlocked) "Allow installs" else "Install update"
        state.update != null -> "Update now"
        else -> "Close"
    }
    val dismissLabel = when {
        state.checking || state.downloading -> null
        state.update != null && !ready -> "Later"
        state.error != null -> "Close"
        ready -> "Close"
        else -> null
    }
    return UpdateDialogButtonLabels(
        confirmLabel = confirmLabel,
        dismissLabel = dismissLabel,
    )
}
