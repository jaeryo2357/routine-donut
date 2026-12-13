package dev.routinedonut

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import dev.routinedonut.domain.model.*
import dev.routinedonut.presentation.home.*
import java.time.*

val appFont =
    FontFamily(Font(R.font.pretendard), Font(R.font.pretendard_semibold, FontWeight.SemiBold))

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
        setContent {
            MaterialTheme(
                colorScheme =
                    lightColorScheme(
                        primary = accent,
                        background = paper,
                        surface = paper,
                        onSurface = ink,
                    )
            ) {
                Surface(Modifier.fillMaxSize()) {
                    ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = appFont)) {
                        PlannerRoute(planner)
                    }
                }
            }
        }
    }
}
