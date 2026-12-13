package dev.routinedonut.presentation.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.navigation3.ui.NavDisplay

// Detail -> Today is also a stack pop, but should keep the standard tab transition.
internal fun Screen.slidesDownTo(destination: Any): Boolean =
    this == Screen.Editor || (this == Screen.Detail && destination == Screen.History.name)

private fun slideDown() =
    EnterTransition.None togetherWith
        slideOutVertically(tween(240, easing = FastOutLinearInEasing)) { it }

@OptIn(ExperimentalAnimationApi::class)
internal fun Screen.transitionMetadata(): Map<String, Any> {
    if (this != Screen.Detail && this != Screen.Editor) return emptyMap()
    return NavDisplay.transitionSpec {
        slideInVertically(tween(320, easing = LinearOutSlowInEasing)) { it } togetherWith
            ExitTransition.KeepUntilTransitionsFinished
    } + NavDisplay.popTransitionSpec {
        if (slidesDownTo(targetState.key)) slideDown() else null
    } + NavDisplay.predictivePopTransitionSpec { _ ->
        if (slidesDownTo(targetState.key)) slideDown() else null
    }
}
