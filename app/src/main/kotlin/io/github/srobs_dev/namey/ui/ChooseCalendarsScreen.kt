package io.github.srobs_dev.namey.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.srobs_dev.namey.R
import io.github.srobs_dev.namey.data.CalendarChoice
import io.github.srobs_dev.namey.data.CalendarInfo
import io.github.srobs_dev.namey.ui.theme.LocalLook
import io.github.srobs_dev.namey.ui.theme.card
import java.util.Locale

/**
 * The first choice of calendars, also when the chosen ones are no longer in the app ([gone]).
 * Nothing is ticked: the user decides.
 */
@Composable
fun ChooseCalendarsScreen(gone: List<String>, onDone: (List<CalendarChoice>) -> Unit, modifier: Modifier = Modifier) {
    var order by rememberSaveable { mutableStateOf(CalendarInfo.entries.map { it.id }) }
    var ticked by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val choices = order.mapNotNull { id -> CalendarInfo.find(id)?.let { CalendarChoice(it, id in ticked) } }
    val look = LocalLook.current

    ScreenColumn(modifier) {
        Logo()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ScreenTitle(stringResource(R.string.choose_title))
            Text(
                text = stringResource(R.string.choose_text),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        gone.forEach {
            Text(
                text = stringResource(R.string.calendar_gone, it.uppercase(Locale.ROOT)),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .card(look)
                .padding(start = 4.dp, end = 16.dp, bottom = look.cardFrame.bottom),
        ) {
            CalendarList(choices, switches = false) { list ->
                order = list.map { it.calendar.id }
                ticked = list.filter { it.on }.map { it.calendar.id }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { onDone(choices) },
                enabled = choices.any { it.on },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = look.buttonShape,
                colors = ButtonDefaults.buttonColors(),
            ) {
                Text(stringResource(R.string.choose_continue))
            }
            Text(
                text = stringResource(R.string.choose_at_least_one),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
