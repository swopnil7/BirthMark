package io.github.swopnil.birthmark.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LocalAppWidgetOptions
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import io.github.swopnil.birthmark.MainActivity
import io.github.swopnil.birthmark.R
import io.github.swopnil.birthmark.core.data.PersonRepository
import io.github.swopnil.birthmark.core.data.SettingsRepository
import java.time.LocalDate
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * The two widget designs BirthMark ships. Both picker entries (2-row and compact)
 * share the same resizing range: if a placed widget is resized between 1 and 2
 * rows tall, its design switches to match the new height (see [effectiveVariantForHeight]).
 * The variants only set each entry's *default* size in the picker.
 */
enum class WidgetVariant(
    val maxEntries: Int,
    val defaultWidthDp: Int,
    val defaultHeightDp: Int,
) {
    TWO_ROW(maxEntries = 3, defaultWidthDp = 320, defaultHeightDp = 170),
    ONE_ROW(maxEntries = 2, defaultWidthDp = 320, defaultHeightDp = 80),
}

/** 2-row widget by default (4×2 target; can be resized down to a 1-row design). */
class NextUpWidget : BaseNextUpWidget() {
    override val variant: WidgetVariant
        get() = WidgetVariant.TWO_ROW
}

/** Compact widget by default (4×1 target; can be resized up to a 2-row design). */
class NextUpCompactWidget : BaseNextUpWidget() {
    override val variant: WidgetVariant
        get() = WidgetVariant.ONE_ROW
}

abstract class BaseNextUpWidget : GlanceAppWidget(), KoinComponent {
    private val personRepository: PersonRepository by inject()
    private val settingsRepository: SettingsRepository by inject()

    protected abstract val variant: WidgetVariant

    override val sizeMode: SizeMode = SizeMode.Responsive(variant.responsiveSizes())

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = settingsRepository.current()
        // Always load enough entries for the taller design: a widget placed as
        // compact may have been resized up to 2 rows (and vice versa).
        val entries = buildWidgetEntries(
            context = context,
            people = personRepository.getAll(),
            settings = settings,
            today = LocalDate.now(),
            limit = MAX_ENTRIES_ACROSS_DESIGNS,
        )
        val strings = widgetStrings(context)
        val colors = widgetColorProviders(context, settings)

        provideContent {
            GlanceTheme(colors = colors) {
                NextUpContent(entries = entries, strings = strings, variant = variant)
            }
        }
    }
}

private fun WidgetVariant.responsiveSizes(): Set<DpSize> = setOf(
    // 2/3/4 columns × 1/2 rows — every size either placed widget can be resized to.
    DpSize(180.dp, 80.dp),
    DpSize(260.dp, 80.dp),
    DpSize(340.dp, 80.dp),
    DpSize(180.dp, 170.dp),
    DpSize(260.dp, 170.dp),
    DpSize(340.dp, 170.dp),
)

private const val MAX_ENTRIES_ACROSS_DESIGNS = 3

/**
 * Which design a widget instance shows at its current height. Heights at or above
 * [TWO_ROW_MIN_HEIGHT_DP] (roughly 2 launcher rows) use the full design; anything
 * shorter uses the compact design. Falls back to the placed variant when the
 * launcher hasn't reported a height (e.g. in previews).
 */
internal fun effectiveVariantForHeight(
    heightDp: Int,
    fallback: WidgetVariant,
): WidgetVariant = when {
    heightDp <= 0 -> fallback
    heightDp >= TWO_ROW_MIN_HEIGHT_DP -> WidgetVariant.TWO_ROW
    else -> WidgetVariant.ONE_ROW
}

private const val TWO_ROW_MIN_HEIGHT_DP = 120

@Composable
internal fun NextUpContent(
    entries: List<WidgetEntry>,
    strings: WidgetStrings,
    variant: WidgetVariant,
) {
    // LocalSize is the widget's actual current size (it drives SizeMode.Responsive);
    // the app-widget options bundle only carries the provider's min sizes on some
    // launchers, so it is kept merely as a fallback for previews.
    val actualSize = LocalSize.current
    val options = LocalAppWidgetOptions.current
    val widthDp = when {
        actualSize.width.value > 0f -> actualSize.width.value.toInt()
        else -> options
            .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            .takeIf { it > 0 }
            ?: variant.defaultWidthDp
    }
    val heightDp = when {
        actualSize.height.value > 0f -> actualSize.height.value.toInt()
        else -> options
            .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            .takeIf { it > 0 }
            ?: variant.defaultHeightDp
    }
    // The placed variant is only the default: resizing across 1↔2 rows switches design.
    val effectiveVariant = effectiveVariantForHeight(heightDp, variant)
    val metrics = widgetMetrics(
        variant = effectiveVariant,
        widthDp = widthDp,
        heightDp = heightDp,
        entryCount = entries.size,
    )
    val visibleEntries = entries.take(metrics.maxEntries)

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.background)
            .cornerRadius(metrics.cornerRadius)
            .padding(
                horizontal = metrics.horizontalPadding,
                vertical = metrics.verticalPadding,
            ),
        // Centering splits any slack between the responsive bucket size and the
        // launcher-allocated size evenly top/bottom instead of pooling it below.
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (metrics.extraTopSpacer > 0.dp) {
            Spacer(GlanceModifier.height(metrics.extraTopSpacer))
        }
        if (metrics.showHeader) {
            WidgetHeader(strings = strings, metrics = metrics)
            Spacer(GlanceModifier.height(metrics.headerGap))
        }
        if (visibleEntries.isEmpty()) {
            EmptyState(strings = strings, metrics = metrics)
        } else {
            visibleEntries.forEachIndexed { index, entry ->
                if (index > 0) {
                    Spacer(
                        GlanceModifier
                            .fillMaxWidth()
                            .height(metrics.dividerHeight)
                            .background(GlanceTheme.colors.surfaceVariant),
                    )
                }
                EntryRow(entry = entry, metrics = metrics)
            }
        }
        if (metrics.extraBottomSpacer > 0.dp) {
            Spacer(GlanceModifier.height(metrics.extraBottomSpacer))
        }
    }
}

@Composable
private fun WidgetHeader(strings: WidgetStrings, metrics: WidgetMetrics) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(metrics.headerIconSize)
                .background(GlanceTheme.colors.primaryContainer)
                .cornerRadius(metrics.headerIconRadius),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_tile_birthmark),
                contentDescription = null,
                modifier = GlanceModifier.size(metrics.headerGlyphSize),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimaryContainer),
            )
        }
        Spacer(GlanceModifier.width(metrics.headerSpacer))
        Text(
            text = strings.title,
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = metrics.titleSize,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
        if (metrics.showSeeAll) {
            Text(
                text = strings.seeAll,
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = metrics.seeAllSize,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EntryRow(entry: WidgetEntry, metrics: WidgetMetrics) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(metrics.rowHeight)
            .clickable(openPersonAction(entry.personId)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(metrics.avatarSize)
                .background(GlanceTheme.colors.secondaryContainer)
                .cornerRadius(metrics.avatarRadius),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = entry.initials,
                style = TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = metrics.avatarTextSize,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
        Spacer(GlanceModifier.width(metrics.avatarSpacing))
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = entry.name,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = metrics.nameSize,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
            if (metrics.showSubtitle) {
                Text(
                    text = entry.subtitle,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = metrics.subtitleSize,
                    ),
                    maxLines = 1,
                )
            }
        }
        Spacer(GlanceModifier.width(metrics.trailingSpacing))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = entry.countdown,
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = metrics.countdownSize,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
            if (metrics.showDate) {
                Text(
                    text = entry.date,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = metrics.dateSize,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun EmptyState(strings: WidgetStrings, metrics: WidgetMetrics) {
    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(actionStartActivity<MainActivity>())
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = strings.emptyTitle,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = metrics.nameSize,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
        if (metrics.showSubtitle) {
            Text(
                text = strings.emptyBody,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = metrics.subtitleSize,
                    textAlign = TextAlign.Center,
                ),
                maxLines = 2,
            )
        }
    }
}

/**
 * Per-variant styling. Width selects a bucket (2, 3 or 4 columns); height selects
 * the design itself (see [effectiveVariantForHeight]) and then how much each row
 * stretches. Rows are pinned to an explicit height computed from the widget height
 * so content fills the widget exactly — no dead space, no clipping.
 */
internal data class WidgetMetrics(
    val maxEntries: Int,
    val showHeader: Boolean,
    val showSeeAll: Boolean,
    val showSubtitle: Boolean,
    val showDate: Boolean,
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    /** Extra space inside the centered content group, used to offset the small
     *  top/bottom asymmetry left by the header/row internal slack. */
    val extraTopSpacer: Dp,
    val extraBottomSpacer: Dp,
    val cornerRadius: Dp,
    val headerIconSize: Dp,
    val headerIconRadius: Dp,
    val headerGlyphSize: Dp,
    val headerSpacer: Dp,
    val titleSize: TextUnit,
    val seeAllSize: TextUnit,
    val headerGap: Dp,
    val dividerHeight: Dp,
    val avatarSize: Dp,
    val avatarRadius: Dp,
    val avatarTextSize: TextUnit,
    val avatarSpacing: Dp,
    val nameSize: TextUnit,
    val subtitleSize: TextUnit,
    val countdownSize: TextUnit,
    val dateSize: TextUnit,
    val rowHeight: Dp,
    val trailingSpacing: Dp,
)

private enum class WidthBucket { NARROW, MEDIUM, WIDE }

private fun widthBucket(widthDp: Int): WidthBucket = when {
    widthDp < NARROW_MAX_WIDTH_DP -> WidthBucket.NARROW
    widthDp < MEDIUM_MAX_WIDTH_DP -> WidthBucket.MEDIUM
    else -> WidthBucket.WIDE
}

internal fun widgetMetrics(
    variant: WidgetVariant,
    widthDp: Int,
    heightDp: Int,
    entryCount: Int,
): WidgetMetrics {
    val bucket = widthBucket(widthDp.coerceIn(MIN_WIDTH_DP, MAX_WIDTH_DP))
    val height = heightDp
        .takeIf { it > 0 }
        ?.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)
        ?.toFloat()
        ?: variant.defaultHeightDp.toFloat()
    val maxEntries = if (entryCount <= 0) 0 else variant.maxEntries.coerceAtMost(entryCount)

    return when (variant) {
        WidgetVariant.TWO_ROW -> twoRowMetrics(bucket, height, maxEntries)
        WidgetVariant.ONE_ROW -> oneRowMetrics(bucket, height, maxEntries)
    }
}

private fun twoRowMetrics(
    bucket: WidthBucket,
    height: Float,
    maxEntries: Int,
): WidgetMetrics {
    val narrow = bucket == WidthBucket.NARROW
    val horizontalPadding = if (narrow) 14f else 16f
    val verticalPadding = (height * 0.07f).coerceIn(8f, 12f)
    val headerIconSize = when (bucket) {
        WidthBucket.NARROW -> 24f
        WidthBucket.MEDIUM -> 26f
        WidthBucket.WIDE -> 28f
    }
    val headerGap = 5f
    val rowCount = maxEntries.coerceAtLeast(1)
    // Reserve 1dp per divider so the pinned rows fit the widget exactly.
    val usableHeight = (height - verticalPadding * 2f - headerIconSize - headerGap -
        (rowCount - 1))
        .coerceAtLeast(rowCount * MIN_ROW_HEIGHT_DP)
    val rowHeight = (usableHeight / rowCount).coerceIn(MIN_ROW_HEIGHT_DP, MAX_TWO_ROW_HEIGHT_DP)
    val scale = (rowHeight / BASE_TWO_ROW_HEIGHT_DP).coerceIn(0.85f, 1.2f)

    return WidgetMetrics(
        maxEntries = maxEntries,
        showHeader = true,
        // Header is short (icon + title + this), so it fits even at 2 columns.
        showSeeAll = true,
        // Header and the two-line rows both fit at 2 columns: the name ellipsizes
        // first, so subtitle/date stay visible instead of dropping information.
        showSubtitle = true,
        showDate = true,
        horizontalPadding = horizontalPadding.dp,
        verticalPadding = verticalPadding.dp,
        // Header text sits lower inside its row than entry text does inside its
        // row, so nudge the whole group down a touch for optical symmetry.
        extraTopSpacer = 4.dp,
        extraBottomSpacer = 0.dp,
        cornerRadius = if (narrow) 20.dp else 24.dp,
        headerIconSize = headerIconSize.dp,
        headerIconRadius = (headerIconSize * 0.32f).dp,
        headerGlyphSize = (headerIconSize * 0.57f).dp,
        headerSpacer = 8.dp,
        titleSize = (if (narrow) 14f else 15f).sp,
        seeAllSize = 11.sp,
        headerGap = headerGap.dp,
        dividerHeight = 1.dp,
        avatarSize = (30f * scale).coerceIn(24f, 36f).dp,
        avatarRadius = (10f * scale).dp,
        avatarTextSize = (11f * scale).sp,
        avatarSpacing = if (narrow) 8.dp else 10.dp,
        nameSize = (13.5f * scale).sp,
        subtitleSize = (10.5f * scale).sp,
        countdownSize = (11.5f * scale).sp,
        dateSize = (10.5f * scale).sp,
        rowHeight = rowHeight.dp,
        trailingSpacing = 8.dp,
    )
}

private fun oneRowMetrics(
    bucket: WidthBucket,
    height: Float,
    maxEntries: Int,
): WidgetMetrics {
    val narrow = bucket == WidthBucket.NARROW
    val verticalPadding = (height * 0.07f).coerceIn(5f, 8f)
    val rowCount = maxEntries.coerceAtLeast(1)
    val usableHeight = (height - verticalPadding * 2f - (rowCount - 1))
        .coerceAtLeast(rowCount * MIN_ROW_HEIGHT_DP)
    val rowHeight = (usableHeight / rowCount).coerceIn(MIN_ROW_HEIGHT_DP, MAX_ONE_ROW_HEIGHT_DP)

    // Deliberately smaller than the 2-row widget: two glanceable entries in one strip.
    return WidgetMetrics(
        maxEntries = maxEntries,
        showHeader = false,
        showSeeAll = false,
        // Two short lines fit the compact rows even at 2 columns; the name
        // ellipsizes before anything important is dropped.
        showSubtitle = true,
        showDate = true,
        horizontalPadding = if (narrow) 12.dp else 14.dp,
        verticalPadding = verticalPadding.dp,
        // Opposite nudge to the 2-row design: here the first row's text sits
        // slightly low, so shift the group up a touch.
        extraTopSpacer = 0.dp,
        extraBottomSpacer = 4.dp,
        cornerRadius = if (narrow) 18.dp else 20.dp,
        headerIconSize = 0.dp,
        headerIconRadius = 0.dp,
        headerGlyphSize = 0.dp,
        headerSpacer = 0.dp,
        titleSize = 0.sp,
        seeAllSize = 0.sp,
        headerGap = 0.dp,
        dividerHeight = 1.dp,
        avatarSize = if (narrow) 22.dp else 26.dp,
        avatarRadius = if (narrow) 8.dp else 9.dp,
        avatarTextSize = if (narrow) 9.5.sp else 10.sp,
        avatarSpacing = if (narrow) 8.dp else 10.dp,
        nameSize = if (narrow) 11.sp else 12.sp,
        subtitleSize = 9.5.sp,
        countdownSize = if (narrow) 10.sp else 10.5.sp,
        dateSize = 9.5.sp,
        rowHeight = rowHeight.dp,
        trailingSpacing = 6.dp,
    )
}

private val PersonIdKey = ActionParameters.Key<Long>(MainActivity.EXTRA_OPEN_PERSON_ID)

private fun openPersonAction(personId: Long): Action =
    actionStartActivity<MainActivity>(
        actionParametersOf(PersonIdKey to personId),
    )

private const val MIN_WIDTH_DP = 120
private const val MAX_WIDTH_DP = 700
private const val MIN_HEIGHT_DP = 60
private const val MAX_HEIGHT_DP = 800

// Roughly the 2-column / 3-column boundaries across common launchers.
private const val NARROW_MAX_WIDTH_DP = 210
private const val MEDIUM_MAX_WIDTH_DP = 300

private const val BASE_TWO_ROW_HEIGHT_DP = 40f
private const val MIN_ROW_HEIGHT_DP = 28f
private const val MAX_TWO_ROW_HEIGHT_DP = 48f
private const val MAX_ONE_ROW_HEIGHT_DP = 42f
