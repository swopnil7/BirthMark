package io.github.swopnil.birthmark.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.uiautomator.By
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val PACKAGE_NAME = "io.github.swopnil.birthmark"

@LargeTest
@RunWith(AndroidJUnit4::class)
class PeopleScrollBenchmark {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun scrollPeopleList() {
        benchmarkRule.measureRepeated(
            packageName = PACKAGE_NAME,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.Partial(),
            iterations = 5,
            startupMode = StartupMode.WARM,
            setupBlock = {
                pressHome()
                startActivityAndWait()
                device.findObject(By.text("People")).click()
                device.waitForIdle()
            },
        ) {
            repeat(3) {
                device.swipe(
                    device.displayWidth / 2,
                    (device.displayHeight * 0.75f).toInt(),
                    device.displayWidth / 2,
                    (device.displayHeight * 0.25f).toInt(),
                    10,
                )
                device.waitForIdle()
            }
        }
    }

    @Test
    fun switchPagerTabs() {
        benchmarkRule.measureRepeated(
            packageName = PACKAGE_NAME,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.Partial(),
            iterations = 5,
            startupMode = StartupMode.WARM,
            setupBlock = {
                pressHome()
                startActivityAndWait()
            },
        ) {
            device.findObject(By.text("Calendar")).click()
            device.waitForIdle()
            device.findObject(By.text("People")).click()
            device.waitForIdle()
            device.findObject(By.text("Today")).click()
            device.waitForIdle()
        }
    }
}
