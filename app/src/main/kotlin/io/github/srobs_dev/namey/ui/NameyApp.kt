package io.github.srobs_dev.namey.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.Appearance
import io.github.srobs_dev.namey.data.NameDayCalendar
import java.time.LocalDate

private enum class Tab(@param:StringRes val label: Int, @param:DrawableRes val icon: Int) {
    TODAY(R.string.tab_today, R.drawable.ic_calendar),
    SEARCH(R.string.tab_search, R.drawable.ic_search),
    SETTINGS(R.string.tab_settings, R.drawable.ic_settings),
}

@Composable
fun NameyApp(
    today: LocalDate,
    calendar: NameDayCalendar,
    onCongratulate: () -> Unit,
    appearance: Appearance,
    onAppearanceChange: (Appearance) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    // Keeps the typed name and the scroll position while another tab is open.
    val tabStates = rememberSaveableStateHolder()

    BackHandler(enabled = tab != Tab.TODAY) { tab = Tab.TODAY }

    Scaffold(
        bottomBar = {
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
        },
    ) { innerPadding ->
        val modifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding()
        tabStates.SaveableStateProvider(tab) {
            when (tab) {
                Tab.TODAY -> TodayScreen(today, calendar, onCongratulate, modifier)
                Tab.SEARCH -> SearchScreen(today, calendar, modifier)
                Tab.SETTINGS -> SettingsScreen(appearance, onAppearanceChange, modifier)
            }
        }
    }
}
