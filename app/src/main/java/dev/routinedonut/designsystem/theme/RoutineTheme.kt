package dev.routinedonut.designsystem.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.*
import dev.routinedonut.R

val semi = FontWeight.SemiBold
val appFont =
    FontFamily(Font(R.font.pretendard), Font(R.font.pretendard_semibold, FontWeight.SemiBold))

@Composable
fun RoutineTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme =
            lightColorScheme(primary = accent, background = paper, surface = paper, onSurface = ink)
    ) {
        Surface(Modifier.fillMaxSize()) {
            ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = appFont), content)
        }
    }
}
