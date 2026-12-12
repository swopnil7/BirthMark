package io.github.swopnil.birthmark.feature.update

import com.google.common.truth.Truth.assertThat
import io.github.swopnil.birthmark.core.update.AvailableUpdate
import java.io.File
import org.junit.Test

class UpdateDialogButtonsTest {

    private val update = AvailableUpdate(
        versionName = "0.3.0-alpha",
        releaseNotes = "Notes",
        apkUrl = "https://example.com/app.apk",
        apkName = "app.apk",
        apkSizeBytes = 1L,
        releaseUrl = "https://example.com/release",
    )

    @Test
    fun `up to date shows a single close button`() {
        val labels = updateDialogButtonLabels(UpdateUiState(visible = true))

        assertThat(labels.confirmLabel).isEqualTo("Close")
        assertThat(labels.dismissLabel).isNull()
    }

    @Test
    fun `available update shows update now and later`() {
        val labels = updateDialogButtonLabels(
            UpdateUiState(visible = true, update = update),
        )

        assertThat(labels.confirmLabel).isEqualTo("Update now")
        assertThat(labels.dismissLabel).isEqualTo("Later")
    }

    @Test
    fun `downloaded update shows install and close`() {
        val labels = updateDialogButtonLabels(
            UpdateUiState(visible = true, update = update, downloadedFile = File("app.apk")),
        )

        assertThat(labels.confirmLabel).isEqualTo("Install update")
        assertThat(labels.dismissLabel).isEqualTo("Close")
    }

    @Test
    fun `blocked install asks to allow installs`() {
        val labels = updateDialogButtonLabels(
            UpdateUiState(
                visible = true,
                update = update,
                downloadedFile = File("app.apk"),
                installBlocked = true,
            ),
        )

        assertThat(labels.confirmLabel).isEqualTo("Allow installs")
        assertThat(labels.dismissLabel).isEqualTo("Close")
    }

    @Test
    fun `failed check shows try again and close`() {
        val labels = updateDialogButtonLabels(
            UpdateUiState(visible = true, error = "Couldn't check"),
        )

        assertThat(labels.confirmLabel).isEqualTo("Try again")
        assertThat(labels.dismissLabel).isEqualTo("Close")
    }

    @Test
    fun `failed download shows try again and later`() {
        val labels = updateDialogButtonLabels(
            UpdateUiState(visible = true, update = update, error = "Download failed"),
        )

        assertThat(labels.confirmLabel).isEqualTo("Try again")
        assertThat(labels.dismissLabel).isEqualTo("Later")
    }

    @Test
    fun `checking and downloading show no buttons`() {
        assertThat(
            updateDialogButtonLabels(UpdateUiState(visible = true, checking = true))
                .confirmLabel,
        ).isNull()
        assertThat(
            updateDialogButtonLabels(UpdateUiState(visible = true, checking = true))
                .dismissLabel,
        ).isNull()
        assertThat(
            updateDialogButtonLabels(
                UpdateUiState(visible = true, update = update, downloading = true),
            ).confirmLabel,
        ).isNull()
        assertThat(
            updateDialogButtonLabels(
                UpdateUiState(visible = true, update = update, downloading = true),
            ).dismissLabel,
        ).isNull()
    }
}
