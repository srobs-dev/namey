package io.github.srobs_dev.namey

import android.text.format.DateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

// Making a formatter is slow and a long list needs the same one for every row.
private val formatters = ConcurrentHashMap<Pair<String, Locale>, DateTimeFormatter>()

/** Formats the date with the fields in [skeleton], ordered the way [locale] does it. */
fun LocalDate.localized(skeleton: String, locale: Locale): String =
    format(
        formatters.getOrPut(skeleton to locale) {
            DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
        },
    )
