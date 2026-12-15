package io.github.srobs_dev.namey

import android.text.format.DateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formats the date with the fields in [skeleton], ordered the way [locale] does it. */
fun LocalDate.localized(skeleton: String, locale: Locale): String =
    format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
