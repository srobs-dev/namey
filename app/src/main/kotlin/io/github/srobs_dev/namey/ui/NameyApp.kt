package io.github.srobs_dev.namey.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.Appearance
import io.github.srobs_dev.namey.data.CalendarChoice
import io.github.srobs_dev.namey.data.CalendarInfo
import io.github.srobs_dev.namey.data.Language
import io.github.srobs_dev.namey.data.Name
import io.github.srobs_dev.namey.data.Settings
import io.github.srobs_dev.namey.data.NameDayCalendar
import io.github.srobs_dev.namey.data.Theme
import io.github.srobs_dev.namey.ui.theme.LocalLook
import io.github.srobs_dev.namey.ui.theme.Look
import io.github.srobs_dev.namey.ui.theme.framed
import io.github.srobs_dev.namey.ui.theme.glowing
import java.time.LocalDate
import java.time.MonthDay

private enum class Tab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    TODAY(R.string.tab_today, R.drawable.ic_calendar),
    SEARCH(R.string.tab_search, R.drawable.ic_search),
    SETTINGS(R.string.tab_settings, R.drawable.ic_settings),
}

@Composable
fun NameyApp(
    today: LocalDate,
    calendar: NameDayCalendar,
    enabled: List<CalendarInfo>,
    onCongratulate: () -> Unit,
    onStar: (Name, MonthDay, Boolean) -> Unit,
    appearance: Appearance,
    onAppearanceChange: (Appearance) -> Unit,
    theme: Theme,
    onThemeChange: (Theme) -> Unit,
    calendars: List<CalendarChoice>,
    onCalendarsChange: (List<CalendarChoice>) -> Unit,
    language: Language,
    onLanguageChange: (Language) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    // The day whose names are open, as "2027-06-30", with "|CZ" when it was found in a calendar that is off.
    var openDay by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val settings = remember(context) { Settings(context) }
    var hintDone by remember { mutableStateOf(settings.dayHintDone) }
    val open: (LocalDate, String?) -> Unit = { date, off ->
        // A day of the year calendar that is over this year opens as its next name day.
        val next = generateSequence(date) { MonthDay.from(date).let { day ->
            generateSequence(it.year + 1) { y -> y + 1 }.first(day::isValidYear).let(day::atYear)
        } }.first { !it.isBefore(today) }
        openDay = next.toString() + off?.let { "|$it" }.orEmpty()
        if (!hintDone) {
            hintDone = true
            settings.dayHintDone = true
        }
    }
    // Keeps the typed name and the scroll position while another tab is open.
    val tabStates = rememberSaveableStateHolder()

    BackHandler(enabled = tab != Tab.TODAY) { tab = Tab.TODAY }

    Scaffold(
        bottomBar = {
            if (LocalLook.current.theme == Theme.BLUE) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    Tab.entries.forEach {
                        NavigationBarItem(
                            selected = it == tab,
                            onClick = { tab = it },
                            icon = { Icon(painterResource(it.icon), contentDescription = null) },
                            label = { SingleLineText(stringResource(it.label), LocalTextStyle.current) },
                        )
                    }
                }
            } else {
                ThemedNavigationBar(tab, onSelect = { tab = it })
            }
        },
    ) { innerPadding ->
        val modifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding()
        tabStates.SaveableStateProvider(tab) {
            // The codes of the calendars show only when there is more than one.
            CompositionLocalProvider(LocalShowCodes provides (enabled.size > 1)) {
                when (tab) {
                    Tab.TODAY -> TodayScreen(
                        today, calendar, onCongratulate, onOpen = { open(it, null) },
                        showHint = !hintDone,
                        onCloseHint = {
                            hintDone = true
                            settings.dayHintDone = true
                        },
                        modifier = modifier,
                    )
                    Tab.SEARCH -> SearchScreen(today, calendar, enabled, onOpen = open, modifier = modifier)
                    Tab.SETTINGS -> SettingsScreen(
                        appearance, onAppearanceChange, theme, onThemeChange,
                        calendars, onCalendarsChange, language, onLanguageChange, modifier,
                    )
                }
                openDay?.let { value ->
                    DaySheet(
                        date = LocalDate.parse(value.substringBefore("|")),
                        off = value.substringAfter("|", "").ifEmpty { null },
                        today = today,
                        calendar = calendar,
                        onStar = onStar,
                        onDismiss = { openDay = null },
                    )
                }
            }
        }
    }
}

/** The tabs with a mark in the shape of the theme behind the chosen one. */
@Composable
private fun ThemedNavigationBar(tab: Tab, onSelect: (Tab) -> Unit) {
    val look = LocalLook.current
    val colors = look.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarBackground(look)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .heightIn(min = 80.dp)
            .padding(start = 8.dp, top = 12.dp, end = 8.dp, bottom = 16.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Tab.entries.forEach {
            val selected = it == tab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(it) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp, 32.dp)
                        .background(if (selected) colors.selected else Color.Transparent, look.pillShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(it.icon),
                        contentDescription = null,
                        tint = if (selected) colors.selectedText else colors.muted,
                    )
                }
                val style = MaterialTheme.typography.labelMedium.copy(
                    color = if (selected) colors.primary else colors.muted,
                    fontWeight = FontWeight.SemiBold,
                )
                SingleLineText(stringResource(it.label), if (selected) style.glowing(look) else style)
            }
        }
    }
}

private fun Modifier.navigationBarBackground(look: Look): Modifier {
    val colors = look.colors
    return when (look.theme) {
        Theme.PASTEL -> framed(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = colors.surface,
            shadow = Color(0x143C1E28),
            shadowBlur = 12.dp,
            shadowDrop = (-8).dp,
        )
        else -> {
            val line = if (look.theme == Theme.NEON || look.theme == Theme.BITCOIN) colors.frame else colors.divider
            val width = if (look.theme == Theme.NEON || look.theme == Theme.BITCOIN) 1.5.dp else 1.dp
            background(colors.surface).drawBehind {
                drawRect(line, size = Size(size.width, width.toPx()))
            }
        }
    }
}
