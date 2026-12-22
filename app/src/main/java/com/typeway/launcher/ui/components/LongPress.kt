package com.typeway.launcher.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Observes a long-press without consuming pointer events, so hosted Android widgets and their
 * buttons keep receiving normal touches. Use on containers that need a long-press affordance.
 */
@Composable
fun rememberLongPressModifier(onLongPress: () -> Unit): Modifier {
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    return Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val pointerId = down.id
            val startX = down.position.x
            val startY = down.position.y
            val touchSlopSq = viewConfiguration.touchSlop.let { it * it }

            val completedBeforeTimeout = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == pointerId }
                        ?: return@withTimeoutOrNull false
                    if (!change.pressed) return@withTimeoutOrNull false

                    val dx = change.position.x - startX
                    val dy = change.position.y - startY
                    if (dx * dx + dy * dy > touchSlopSq) return@withTimeoutOrNull false
                }
                @Suppress("UNREACHABLE_CODE")
                false
            }

            // Timeout while the pointer stayed down without moving = long press.
            if (completedBeforeTimeout == null) {
                currentOnLongPress()
            }
        }
    }
}
