package com.uditw.papernotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.uditw.papernotes.ui.capture.CaptureScreen
import com.uditw.papernotes.ui.day.DayScreen
import com.uditw.papernotes.ui.home.HomeScreen
import com.uditw.papernotes.ui.month.MonthScreen
import com.uditw.papernotes.ui.settings.SettingsScreen
import com.uditw.papernotes.ui.theme.PaperNotesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PaperNotesTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppNav()
                }
            }
        }
    }
}

@Composable
fun AppNav() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                onCapture = { nav.navigate("capture?source=camera") },
                onPick    = { nav.navigate("capture?source=gallery") },
                onSettings = { nav.navigate("settings") },
                onMonth = { ym -> nav.navigate("month/$ym") }
            )
        }
        composable("capture?source={source}") { backStack ->
            val source = backStack.arguments?.getString("source") ?: "camera"
            CaptureScreen(source = source, onDone = { nav.popBackStack() })
        }
        composable("month/{ym}") { backStack ->
            val ym = backStack.arguments?.getString("ym") ?: ""
            MonthScreen(yearMonth = ym, onOpenDay = { d -> nav.navigate("day/$d") }, onBack = { nav.popBackStack() })
        }
        composable("day/{date}") { backStack ->
            val date = backStack.arguments?.getString("date") ?: ""
            DayScreen(date = date, onBack = { nav.popBackStack() })
        }
        composable("settings") {
            SettingsScreen(onBack = { nav.popBackStack() })
        }
    }
}
