package io.github.srobs_dev.namey.widget

import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.Theme

// Generated with the widget backgrounds from the approved theme designs.

/** A widget background or text color of a theme: following the phone, light and dark. */
class ThemedResource(val system: Int, val light: Int, val dark: Int)

class WidgetTheme(
    val compact: ThemedResource,
    val square: ThemedResource,
    val medium: ThemedResource,
    val strip: ThemedResource,
    val date: ThemedResource,
    val text: ThemedResource,
    val muted: ThemedResource,
    val accent: ThemedResource,
    val divider: ThemedResource,
    val dateText: ThemedResource,
    val stripDate: ThemedResource,
    val stripText: ThemedResource,
)

fun widgetTheme(theme: Theme): WidgetTheme? =
    when (theme) {
        Theme.BLUE -> null
        Theme.NEON -> WidgetTheme(
            compact = ThemedResource(R.drawable.wt_neon_compact, R.drawable.wt_neon_compact_light, R.drawable.wt_neon_compact_dark),
            square = ThemedResource(R.drawable.wt_neon_square, R.drawable.wt_neon_square_light, R.drawable.wt_neon_square_dark),
            medium = ThemedResource(R.drawable.wt_neon_medium, R.drawable.wt_neon_medium_light, R.drawable.wt_neon_medium_dark),
            strip = ThemedResource(R.drawable.wt_neon_strip, R.drawable.wt_neon_strip_light, R.drawable.wt_neon_strip_dark),
            date = ThemedResource(R.drawable.wt_neon_date, R.drawable.wt_neon_date_light, R.drawable.wt_neon_date_dark),
            text = ThemedResource(R.color.wt_neon_text, R.color.wt_neon_text_light, R.color.wt_neon_text_dark),
            muted = ThemedResource(R.color.wt_neon_muted, R.color.wt_neon_muted_light, R.color.wt_neon_muted_dark),
            accent = ThemedResource(R.color.wt_neon_accent, R.color.wt_neon_accent_light, R.color.wt_neon_accent_dark),
            divider = ThemedResource(R.color.wt_neon_divider, R.color.wt_neon_divider_light, R.color.wt_neon_divider_dark),
            dateText = ThemedResource(R.color.wt_neon_date_text, R.color.wt_neon_date_text_light, R.color.wt_neon_date_text_dark),
            stripDate = ThemedResource(R.color.wt_neon_strip_date, R.color.wt_neon_strip_date_light, R.color.wt_neon_strip_date_dark),
            stripText = ThemedResource(R.color.wt_neon_strip_text, R.color.wt_neon_strip_text_light, R.color.wt_neon_strip_text_dark),
        )
        Theme.BITCOIN -> WidgetTheme(
            compact = ThemedResource(R.drawable.wt_bitcoin_compact, R.drawable.wt_bitcoin_compact_light, R.drawable.wt_bitcoin_compact_dark),
            square = ThemedResource(R.drawable.wt_bitcoin_square, R.drawable.wt_bitcoin_square_light, R.drawable.wt_bitcoin_square_dark),
            medium = ThemedResource(R.drawable.wt_bitcoin_medium, R.drawable.wt_bitcoin_medium_light, R.drawable.wt_bitcoin_medium_dark),
            strip = ThemedResource(R.drawable.wt_bitcoin_strip, R.drawable.wt_bitcoin_strip_light, R.drawable.wt_bitcoin_strip_dark),
            date = ThemedResource(R.drawable.wt_bitcoin_date, R.drawable.wt_bitcoin_date_light, R.drawable.wt_bitcoin_date_dark),
            text = ThemedResource(R.color.wt_bitcoin_text, R.color.wt_bitcoin_text_light, R.color.wt_bitcoin_text_dark),
            muted = ThemedResource(R.color.wt_bitcoin_muted, R.color.wt_bitcoin_muted_light, R.color.wt_bitcoin_muted_dark),
            accent = ThemedResource(R.color.wt_bitcoin_accent, R.color.wt_bitcoin_accent_light, R.color.wt_bitcoin_accent_dark),
            divider = ThemedResource(R.color.wt_bitcoin_divider, R.color.wt_bitcoin_divider_light, R.color.wt_bitcoin_divider_dark),
            dateText = ThemedResource(R.color.wt_bitcoin_date_text, R.color.wt_bitcoin_date_text_light, R.color.wt_bitcoin_date_text_dark),
            stripDate = ThemedResource(R.color.wt_bitcoin_strip_date, R.color.wt_bitcoin_strip_date_light, R.color.wt_bitcoin_strip_date_dark),
            stripText = ThemedResource(R.color.wt_bitcoin_strip_text, R.color.wt_bitcoin_strip_text_light, R.color.wt_bitcoin_strip_text_dark),
        )
        Theme.PASTEL -> WidgetTheme(
            compact = ThemedResource(R.drawable.wt_pastel_compact, R.drawable.wt_pastel_compact_light, R.drawable.wt_pastel_compact_dark),
            square = ThemedResource(R.drawable.wt_pastel_square, R.drawable.wt_pastel_square_light, R.drawable.wt_pastel_square_dark),
            medium = ThemedResource(R.drawable.wt_pastel_medium, R.drawable.wt_pastel_medium_light, R.drawable.wt_pastel_medium_dark),
            strip = ThemedResource(R.drawable.wt_pastel_strip, R.drawable.wt_pastel_strip_light, R.drawable.wt_pastel_strip_dark),
            date = ThemedResource(R.drawable.wt_pastel_date, R.drawable.wt_pastel_date_light, R.drawable.wt_pastel_date_dark),
            text = ThemedResource(R.color.wt_pastel_text, R.color.wt_pastel_text_light, R.color.wt_pastel_text_dark),
            muted = ThemedResource(R.color.wt_pastel_muted, R.color.wt_pastel_muted_light, R.color.wt_pastel_muted_dark),
            accent = ThemedResource(R.color.wt_pastel_accent, R.color.wt_pastel_accent_light, R.color.wt_pastel_accent_dark),
            divider = ThemedResource(R.color.wt_pastel_divider, R.color.wt_pastel_divider_light, R.color.wt_pastel_divider_dark),
            dateText = ThemedResource(R.color.wt_pastel_date_text, R.color.wt_pastel_date_text_light, R.color.wt_pastel_date_text_dark),
            stripDate = ThemedResource(R.color.wt_pastel_strip_date, R.color.wt_pastel_strip_date_light, R.color.wt_pastel_strip_date_dark),
            stripText = ThemedResource(R.color.wt_pastel_strip_text, R.color.wt_pastel_strip_text_light, R.color.wt_pastel_strip_text_dark),
        )
        Theme.FOREST -> WidgetTheme(
            compact = ThemedResource(R.drawable.wt_forest_compact, R.drawable.wt_forest_compact_light, R.drawable.wt_forest_compact_dark),
            square = ThemedResource(R.drawable.wt_forest_square, R.drawable.wt_forest_square_light, R.drawable.wt_forest_square_dark),
            medium = ThemedResource(R.drawable.wt_forest_medium, R.drawable.wt_forest_medium_light, R.drawable.wt_forest_medium_dark),
            strip = ThemedResource(R.drawable.wt_forest_strip, R.drawable.wt_forest_strip_light, R.drawable.wt_forest_strip_dark),
            date = ThemedResource(R.drawable.wt_forest_date, R.drawable.wt_forest_date_light, R.drawable.wt_forest_date_dark),
            text = ThemedResource(R.color.wt_forest_text, R.color.wt_forest_text_light, R.color.wt_forest_text_dark),
            muted = ThemedResource(R.color.wt_forest_muted, R.color.wt_forest_muted_light, R.color.wt_forest_muted_dark),
            accent = ThemedResource(R.color.wt_forest_accent, R.color.wt_forest_accent_light, R.color.wt_forest_accent_dark),
            divider = ThemedResource(R.color.wt_forest_divider, R.color.wt_forest_divider_light, R.color.wt_forest_divider_dark),
            dateText = ThemedResource(R.color.wt_forest_date_text, R.color.wt_forest_date_text_light, R.color.wt_forest_date_text_dark),
            stripDate = ThemedResource(R.color.wt_forest_strip_date, R.color.wt_forest_strip_date_light, R.color.wt_forest_strip_date_dark),
            stripText = ThemedResource(R.color.wt_forest_strip_text, R.color.wt_forest_strip_text_light, R.color.wt_forest_strip_text_dark),
        )
        Theme.MOUNTAINS -> WidgetTheme(
            compact = ThemedResource(R.drawable.wt_mountains_compact, R.drawable.wt_mountains_compact_light, R.drawable.wt_mountains_compact_dark),
            square = ThemedResource(R.drawable.wt_mountains_square, R.drawable.wt_mountains_square_light, R.drawable.wt_mountains_square_dark),
            medium = ThemedResource(R.drawable.wt_mountains_medium, R.drawable.wt_mountains_medium_light, R.drawable.wt_mountains_medium_dark),
            strip = ThemedResource(R.drawable.wt_mountains_strip, R.drawable.wt_mountains_strip_light, R.drawable.wt_mountains_strip_dark),
            date = ThemedResource(R.drawable.wt_mountains_date, R.drawable.wt_mountains_date_light, R.drawable.wt_mountains_date_dark),
            text = ThemedResource(R.color.wt_mountains_text, R.color.wt_mountains_text_light, R.color.wt_mountains_text_dark),
            muted = ThemedResource(R.color.wt_mountains_muted, R.color.wt_mountains_muted_light, R.color.wt_mountains_muted_dark),
            accent = ThemedResource(R.color.wt_mountains_accent, R.color.wt_mountains_accent_light, R.color.wt_mountains_accent_dark),
            divider = ThemedResource(R.color.wt_mountains_divider, R.color.wt_mountains_divider_light, R.color.wt_mountains_divider_dark),
            dateText = ThemedResource(R.color.wt_mountains_date_text, R.color.wt_mountains_date_text_light, R.color.wt_mountains_date_text_dark),
            stripDate = ThemedResource(R.color.wt_mountains_strip_date, R.color.wt_mountains_strip_date_light, R.color.wt_mountains_strip_date_dark),
            stripText = ThemedResource(R.color.wt_mountains_strip_text, R.color.wt_mountains_strip_text_light, R.color.wt_mountains_strip_text_dark),
        )
    }
