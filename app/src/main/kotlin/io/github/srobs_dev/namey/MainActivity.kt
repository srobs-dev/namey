package io.github.srobs_dev.namey

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.srobs_dev.namey.ui.TodayScreen
import io.github.srobs_dev.namey.ui.theme.NameyTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private var today by mutableStateOf(LocalDate.now())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NameyTheme {
                TodayScreen(today)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The app may have been left open since yesterday.
        today = LocalDate.now()
    }
}
