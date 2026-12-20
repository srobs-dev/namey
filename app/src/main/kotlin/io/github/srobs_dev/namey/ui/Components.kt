package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.srobs_dev.namey.localized
import io.github.srobs_dev.namey.ui.theme.LocalLook
import io.github.srobs_dev.namey.ui.theme.card
import java.time.LocalDate

/** The scrolling column that every screen is built from. */
@Composable
fun ScreenColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        content = content,
    )
}

@Composable
fun ScreenTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** A titled card with rows. */
@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(title)
        val look = LocalLook.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .card(look)
                .padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 4.dp + look.cardFrame.bottom),
            content = content,
        )
    }
}

/** Shrinks the text when it is too wide, so that a word never breaks in the middle. */
@Composable
fun SingleLineText(text: String, style: TextStyle, onTextLayout: (TextLayoutResult) -> Unit = {}) {
    Text(
        text = text,
        style = style,
        maxLines = 1,
        autoSize = ShrinkToFit(style.fontSize),
        onTextLayout = onTextLayout,
    )
}

/** Tries the full size first. It nearly always fits, which keeps long lists fast. */
private data class ShrinkToFit(val fullSize: TextUnit) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        fun fits(size: TextUnit) = !performLayout(constraints, text, size).hasVisualOverflow
        if (fits(fullSize)) return fullSize
        var fitting = 8f
        var tooLarge = fullSize.value
        while (tooLarge - fitting > 0.25f) {
            val middle = (fitting + tooLarge) / 2
            if (fits(middle.sp)) fitting = middle else tooLarge = middle
        }
        return fitting.sp
    }
}

/** Formats the date in the language the app is shown in. */
@Composable
fun LocalDate.localized(skeleton: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(this, skeleton, locale) { localized(skeleton, locale) }
}
