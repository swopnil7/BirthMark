package io.github.swopnil.birthmark.widget

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class WidgetMetricsTest {

    // ---------- TWO_ROW (4x2 / 3x2 / 2x2) ----------

    @Test
    fun `two row widget never shows more than three entries`() {
        assertThat(metrics(WidgetVariant.TWO_ROW, widthDp = 320, heightDp = 170).maxEntries)
            .isEqualTo(3)
        assertThat(metrics(WidgetVariant.TWO_ROW, widthDp = 320, heightDp = 260).maxEntries)
            .isEqualTo(3)
    }

    @Test
    fun `two row widget keeps its header at every width`() {
        assertThat(metrics(WidgetVariant.TWO_ROW, widthDp = 160).showHeader).isTrue()
        assertThat(metrics(WidgetVariant.TWO_ROW, widthDp = 320).showHeader).isTrue()
    }

    @Test
    fun `two row widget keeps see all, subtitle and date at every width`() {
        val narrow = metrics(WidgetVariant.TWO_ROW, widthDp = 160)
        val wide = metrics(WidgetVariant.TWO_ROW, widthDp = 320)

        assertThat(narrow.showSeeAll).isTrue()
        assertThat(narrow.showSubtitle).isTrue()
        assertThat(narrow.showDate).isTrue()
        assertThat(wide.showSeeAll).isTrue()
        assertThat(wide.showSubtitle).isTrue()
        assertThat(wide.showDate).isTrue()
    }

    // ---------- ONE_ROW (4x1 / 3x1 / 2x1) ----------

    @Test
    fun `one row widget shows two entries and no header`() {
        val result = metrics(WidgetVariant.ONE_ROW, widthDp = 320, heightDp = 80)

        assertThat(result.maxEntries).isEqualTo(2)
        assertThat(result.showHeader).isFalse()
        assertThat(result.showSeeAll).isFalse()
    }

    @Test
    fun `one row widget uses smaller type and avatars than the two row widget`() {
        val twoRow = metrics(WidgetVariant.TWO_ROW, widthDp = 320, heightDp = 170)
        val oneRow = metrics(WidgetVariant.ONE_ROW, widthDp = 320, heightDp = 80)

        assertThat(oneRow.avatarSize.value).isLessThan(twoRow.avatarSize.value)
        assertThat(oneRow.avatarTextSize.value).isLessThan(twoRow.avatarTextSize.value)
        assertThat(oneRow.nameSize.value).isLessThan(twoRow.nameSize.value)
        assertThat(oneRow.subtitleSize.value).isLessThan(twoRow.subtitleSize.value)
        assertThat(oneRow.countdownSize.value).isLessThan(twoRow.countdownSize.value)
        assertThat(oneRow.horizontalPadding.value).isLessThan(twoRow.horizontalPadding.value)
    }

    @Test
    fun `narrow one row widget keeps subtitle and date with smaller type`() {
        val narrow = metrics(WidgetVariant.ONE_ROW, widthDp = 160)
        val wide = metrics(WidgetVariant.ONE_ROW, widthDp = 320)

        assertThat(narrow.showSubtitle).isTrue()
        assertThat(narrow.showDate).isTrue()
        assertThat(narrow.avatarSize.value).isLessThan(wide.avatarSize.value)
        assertThat(narrow.nameSize.value).isLessThan(wide.nameSize.value)
        assertThat(wide.showSubtitle).isTrue()
        assertThat(wide.showDate).isTrue()
    }

    // ---------- design switching by height ----------

    @Test
    fun `short height uses the compact design regardless of placed variant`() {
        assertThat(effectiveVariantForHeight(80, WidgetVariant.TWO_ROW))
            .isEqualTo(WidgetVariant.ONE_ROW)
        assertThat(effectiveVariantForHeight(80, WidgetVariant.ONE_ROW))
            .isEqualTo(WidgetVariant.ONE_ROW)
    }

    @Test
    fun `tall height uses the two row design regardless of placed variant`() {
        assertThat(effectiveVariantForHeight(170, WidgetVariant.ONE_ROW))
            .isEqualTo(WidgetVariant.TWO_ROW)
        assertThat(effectiveVariantForHeight(170, WidgetVariant.TWO_ROW))
            .isEqualTo(WidgetVariant.TWO_ROW)
    }

    @Test
    fun `unknown height falls back to the placed variant`() {
        assertThat(effectiveVariantForHeight(0, WidgetVariant.TWO_ROW))
            .isEqualTo(WidgetVariant.TWO_ROW)
        assertThat(effectiveVariantForHeight(0, WidgetVariant.ONE_ROW))
            .isEqualTo(WidgetVariant.ONE_ROW)
    }

    @Test
    fun `variants offset their content group toward optical symmetry`() {
        val twoRow = metrics(WidgetVariant.TWO_ROW, widthDp = 320)
        val oneRow = metrics(WidgetVariant.ONE_ROW, widthDp = 320)

        assertThat(twoRow.extraTopSpacer.value).isGreaterThan(twoRow.extraBottomSpacer.value)
        assertThat(oneRow.extraBottomSpacer.value).isGreaterThan(oneRow.extraTopSpacer.value)
    }

    // ---------- shared ----------

    @Test
    fun `empty widget asks for no entries`() {
        assertThat(
            widgetMetrics(
                variant = WidgetVariant.TWO_ROW,
                widthDp = 320,
                heightDp = 170,
                entryCount = 0,
            ).maxEntries,
        ).isEqualTo(0)
        assertThat(
            widgetMetrics(
                variant = WidgetVariant.ONE_ROW,
                widthDp = 320,
                heightDp = 80,
                entryCount = 0,
            ).maxEntries,
        ).isEqualTo(0)
    }

    @Test
    fun `fewer entries than the variant shows all of them`() {
        assertThat(metrics(WidgetVariant.TWO_ROW, widthDp = 320, entryCount = 1).maxEntries)
            .isEqualTo(1)
    }

    @Test
    fun `rows are pinned to a height that fits the widget`() {
        val twoRow = metrics(WidgetVariant.TWO_ROW, widthDp = 320, heightDp = 170)
        val oneRow = metrics(WidgetVariant.ONE_ROW, widthDp = 320, heightDp = 80)

        // Each pinned row must leave room for the text lines it contains.
        assertThat(twoRow.rowHeight.value).isAtLeast(34f)
        assertThat(oneRow.rowHeight.value).isAtLeast(28f)
        assertThat(oneRow.rowHeight.value).isLessThan(42f)
    }

    private fun metrics(
        variant: WidgetVariant,
        widthDp: Int,
        heightDp: Int = variant.defaultHeightDp,
        entryCount: Int = 5,
    ) = widgetMetrics(
        variant = variant,
        widthDp = widthDp,
        heightDp = heightDp,
        entryCount = entryCount,
    )
}
