package io.github.swopnil.birthmark.core.update

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class UpdateVersionTest {
    @Test
    fun `compares numeric versions`() {
        assertThat(compareVersions("0.2.0", "0.1.9")).isGreaterThan(0)
        assertThat(compareVersions("0.2.0", "0.2.0")).isEqualTo(0)
        assertThat(compareVersions("0.10.0", "0.9.9")).isGreaterThan(0)
    }

    @Test
    fun `ignores a leading v`() {
        assertThat(compareVersions("v0.2.0-alpha", "0.2.0-alpha")).isEqualTo(0)
    }

    @Test
    fun `final releases are newer than prereleases`() {
        assertThat(compareVersions("0.2.0", "0.2.0-alpha")).isGreaterThan(0)
        assertThat(compareVersions("0.2.0-beta", "0.2.0-alpha")).isGreaterThan(0)
    }
}
