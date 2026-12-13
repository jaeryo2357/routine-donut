package dev.routinedonut

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import dev.routinedonut.designsystem.theme.RoutineTheme
import dev.routinedonut.presentation.home.PlannerRoute
import dev.routinedonut.presentation.home.PlannerViewModel
import dev.routinedonut.widget.refresh

@dagger.hilt.android.AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        // The app always paints a light surface, even when the device uses dark mode.
        val lightBar =
            SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.BLACK,
            )
        enableEdgeToEdge(statusBarStyle = lightBar, navigationBarStyle = lightBar)
        val planner by viewModels<PlannerViewModel>()
        refresh(this)
        setContent { RoutineTheme { PlannerRoute(planner) } }
    }
}
