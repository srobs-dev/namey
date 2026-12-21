package io.github.srobs_dev.namey.ui

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.Appearance
import io.github.srobs_dev.namey.data.CalendarChoice
import io.github.srobs_dev.namey.data.CalendarInfo
import io.github.srobs_dev.namey.data.Language
import io.github.srobs_dev.namey.data.NameDay
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.data.Theme
import io.github.srobs_dev.namey.ui.theme.CardTraces
import io.github.srobs_dev.namey.ui.theme.Frame
import io.github.srobs_dev.namey.ui.theme.LocalLook
import io.github.srobs_dev.namey.ui.theme.Look
import io.github.srobs_dev.namey.ui.theme.TreeRow
import io.github.srobs_dev.namey.ui.theme.cut
import io.github.srobs_dev.namey.ui.theme.drawShapes
import io.github.srobs_dev.namey.ui.theme.flower
import io.github.srobs_dev.namey.ui.theme.forest
import io.github.srobs_dev.namey.ui.theme.framed
import io.github.srobs_dev.namey.ui.theme.glowing
import io.github.srobs_dev.namey.ui.theme.ridges
import io.github.srobs_dev.namey.ui.theme.rise
import io.github.srobs_dev.namey.ui.theme.NameyTheme
import java.time.LocalDate
import java.time.MonthDay

private const val UPCOMING_COUNT = 5

@Composable
fun TodayScreen(
    today: LocalDate,
    calendar: NameDayCalendar,
    onCongratulate: () -> Unit,
    onOpen: (LocalDate) -> Unit,
    showHint: Boolean,
    onCloseHint: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenColumn(modifier) {
        Logo()
        TodayCard(calendar.on(today), onCongratulate, onOpen = { onOpen(today) })
        if (showHint) DayHint(onCloseHint)
        UpcomingList(
            tomorrow = calendar.on(today.plusDays(1)),
            later = calendar.upcoming(today.plusDays(2), UPCOMING_COUNT),
            onOpen = onOpen,
        )
    }
}

/** The name of the app, written with the N from its icon. */
@Composable
fun Logo() {
    val name = stringResource(R.string.app_name)
    val look = LocalLook.current
    Box(
        Modifier.semantics {
            heading()
            contentDescription = name
        },
    ) {
        // Neon's logo glows; Android draws the blur from version 12 on.
        if (look.glows && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Icon(
                painter = painterResource(R.drawable.logo_letters),
                contentDescription = null,
                modifier = Modifier.graphicsLayer { renderEffect = BlurEffect(7.dp.toPx(), 7.dp.toPx()) },
                tint = look.colors.primary.copy(alpha = 0.65f),
            )
        }
        Icon(
            painter = painterResource(R.drawable.logo_letters),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
        )
        Icon(
            painter = painterResource(R.drawable.logo_flower),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
        )
    }
}

@Composable
private fun TodayCard(nameDay: NameDay, onCongratulate: () -> Unit, onOpen: () -> Unit) {
    val names = nameDay.names
    val look = LocalLook.current
    val colors = look.colors
    Column(Modifier.fillMaxWidth()) {
        CompositionLocalProvider(LocalContentColor provides colors.cardText, LocalStarColor provides colors.cardStar) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .todayBackground(look)
                    .clip(look.todayShape)
                    .clickable(onClickLabel = stringResource(R.string.day_open), onClick = onOpen)
                    .padding(todayPadding(look)),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(
                    text = nameDay.date.localized("EEEEdMMMM").replaceFirstChar { it.titlecase() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.cardDate,
                )
                if (names.isEmpty()) {
                    Text(
                        text = stringResource(R.string.today_nobody),
                        style = MaterialTheme.typography.headlineMedium.glowing(look),
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Column {
                        Text(
                            text = pluralStringResource(R.plurals.today_label, names.size),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        val typography = MaterialTheme.typography
                        val style = when (names.size) {
                            1 -> typography.displayMedium
                            2, 3 -> typography.headlineMedium
                            else -> typography.titleLarge
                        }.copy(fontWeight = FontWeight.Bold).glowing(look)
                        names.forEachIndexed { index, name ->
                            if (index > 0) NameDivider(look)
                            Box(
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                NameText(name, style)
                            }
                        }
                    }
                }
                CongratulateButton(look, onCongratulate)
            }
        }
        if (look.theme == Theme.PASTEL) Scallops(colors.card)
    }
}

private fun todayPadding(look: Look) =
    when (look.theme) {
        Theme.FOREST -> PaddingValues(start = 28.dp, top = 28.dp, end = 24.dp, bottom = 28.dp)
        Theme.BITCOIN -> PaddingValues(start = 24.dp, top = 28.dp, end = 24.dp, bottom = 30.dp)
        Theme.PASTEL -> PaddingValues(start = 24.dp, top = 28.dp, end = 24.dp, bottom = 16.dp)
        else -> PaddingValues(horizontal = 24.dp, vertical = 28.dp)
    }

/** The card of each theme with what is drawn on it. */
private fun Modifier.todayBackground(look: Look): Modifier {
    val colors = look.colors
    val shape = look.todayShape
    return when (look.theme) {
        Theme.BLUE -> framed(shape, colors.card)

        Theme.NEON -> framed(
            shape = shape,
            color = colors.card,
            frame = Frame(colors.edge, 2.dp, 2.dp, cut(26.dp - 0.8.dp)),
            shadow = colors.edge.copy(alpha = 0.6f),
            shadowBlur = 9.dp,
            shadowDrop = 0.dp,
        )

        Theme.BITCOIN -> framed(shape, colors.card, Frame(BITCOIN_EDGE, 0.dp, 6.dp, shape))
            .clip(shape)
            .drawBehind { with(CardTraces) { draw(colors.cardDivider, colors.card, 2f, 5f) } }

        Theme.PASTEL -> framed(shape, colors.card)
            .clip(shape)
            .drawBehind {
                val right = size.width / density
                flower(168f, Offset(right + 34 - 168, -30f), colors.watermark)
                flower(64f, Offset(right - 34 - 64, size.height / density - 6 - 64), colors.watermark)
            }

        Theme.FOREST, Theme.MOUNTAINS -> clip(shape)
            .background(Brush.verticalGradient(0f to colors.sky[0], colors.skyStop to colors.sky[1]))
            .drawWithCache {
                val width = size.width / density
                val height = size.height / density
                val shapes = if (look.theme == Theme.FOREST) {
                    // Taller cards, for more names, get taller trees.
                    val k = (height / 334f).coerceIn(0.6f, 1.3f)
                    forest(
                        width,
                        height,
                        listOf(
                            TreeRow(colors.scenery[0], rise(width, 22f * k, 190f * k), 17f, .82f),
                            TreeRow(colors.scenery[1], rise(width, 22f * k, 150f * k), 25f, .93f),
                            TreeRow(colors.scenery[2], rise(width, 26f * k, 112f * k), 35f, 1.02f),
                        ),
                    )
                } else {
                    ridges(width, height, .40f, colors.scenery)
                }
                onDrawBehind {
                    val x = size.width / 342f
                    if (look.theme == Theme.MOUNTAINS) {
                        drawCircle(colors.orb, 26.dp.toPx(), Offset(272f * x, 74f * size.height / 340f))
                    }
                    drawShapes(shapes)
                    if (colors.firefly.isSpecified) {
                        val y = size.height / 334f
                        FIREFLIES.forEach { (cx, cy, r) -> drawCircle(colors.firefly, r.dp.toPx(), Offset(cx * x, cy * y)) }
                    }
                }
            }
    }
}

private val BITCOIN_EDGE = Color(0xFFC26A00)
private val FIREFLIES = listOf(
    Triple(216f, 58f, 2f),
    Triple(252f, 92f, 2.6f),
    Triple(292f, 48f, 1.8f),
    Triple(228f, 132f, 1.8f),
    Triple(318f, 112f, 2.2f),
    Triple(274f, 150f, 2f),
)

/** The line between two names on the card. */
@Composable
private fun NameDivider(look: Look) {
    val color = look.colors.cardDivider
    when (look.theme) {
        Theme.PASTEL -> Canvas(Modifier.fillMaxWidth().height(2.dp)) {
            val dash = 6.dp.toPx()
            drawLine(
                color = color,
                start = Offset(0f, center.y),
                end = Offset(size.width, center.y),
                strokeWidth = size.height,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
            )
        }
        Theme.BITCOIN -> HorizontalDivider(Modifier.width(160.dp), thickness = 2.dp, color = color)
        Theme.FOREST, Theme.MOUNTAINS -> HorizontalDivider(Modifier.width(150.dp), color = color)
        else -> HorizontalDivider(color = color)
    }
}

/** Pastel's card ends in a scalloped edge. */
@Composable
private fun Scallops(color: Color) {
    Canvas(Modifier.fillMaxWidth().height(15.dp).offset(y = (-1).dp).clipToBounds()) {
        val step = 28.5.dp.toPx()
        var x = step / 2
        while (x - step / 2 < size.width) {
            drawCircle(color, 14.2.dp.toPx(), Offset(x, 0f))
            x += step
        }
    }
}

@Composable
private fun CongratulateButton(look: Look, onClick: () -> Unit) {
    val colors = look.colors
    val glow = if (look.theme == Theme.NEON) {
        Modifier.framed(look.buttonShape, colors.button, shadow = colors.button.copy(alpha = 0.6f), shadowBlur = 8.dp, shadowDrop = 0.dp)
    } else {
        Modifier
    }
    Button(
        onClick = onClick,
        modifier = glow.heightIn(min = 48.dp),
        shape = look.buttonShape,
        colors = ButtonDefaults.buttonColors(containerColor = colors.button, contentColor = colors.buttonText),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_share),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        SingleLineText(stringResource(R.string.congratulate), LocalTextStyle.current)
    }
}

/** Tomorrow, even when it has no names, and the next days that have some. */
@Composable
private fun UpcomingList(tomorrow: NameDay, later: List<NameDay>, onOpen: (LocalDate) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(stringResource(R.string.upcoming))
        Column {
            NameDayRow(
                nameDay = tomorrow,
                date = stringResource(R.string.when_tomorrow),
                isFirst = true,
                isLast = later.isEmpty(),
                onClick = { onOpen(tomorrow.date) },
            )
            later.forEachIndexed { index, nameDay ->
                NameDayRow(
                    nameDay = nameDay,
                    date = nameDay.date.localized("EEEdM"),
                    isFirst = false,
                    isLast = index == later.lastIndex,
                    onClick = { onOpen(nameDay.date) },
                )
            }
        }
    }
}

@Preview(locale = "sk", heightDp = 844)
@Composable
private fun TodayScreenPreview() {
    val names = listOf(listOf("Adam", "Eva"), emptyList(), listOf("Štefan"), listOf("Filoména"))
    val calendar = NameDayCalendar(
        country = "SK",
        days = names.withIndex().associate { (i, value) -> MonthDay.of(12, 24 + i) to value },
    )
    NameyTheme {
        NameyApp(
            today = LocalDate.of(2026, 12, 24),
            calendar = calendar,
            enabled = listOf(CalendarInfo.SK),
            onCongratulate = {},
            onStar = { _, _, _ -> },
            appearance = Appearance.SYSTEM,
            onAppearanceChange = {},
            theme = Theme.BLUE,
            onThemeChange = {},
            calendars = listOf(CalendarChoice(CalendarInfo.SK, on = true), CalendarChoice(CalendarInfo.CZ, on = false)),
            onCalendarsChange = {},
            language = Language.SYSTEM,
            onLanguageChange = {},
        )
    }
}

/** Says once that a tap on a day opens it. Gone for good when closed or after the first tap on a day. */
@Composable
private fun DayHint(onClose: () -> Unit) {
    val look = LocalLook.current
    val colors = look.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .framed(look.cardShape, colors.selected)
            .padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.day_hint),
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.selectedText,
        )
        IconButton(onClick = onClose) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.close),
                tint = colors.selectedText,
            )
        }
    }
}
