package nl.vanvrouwerff.iptv

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.pointerInput

// Keep TV focus, semantics and key handlers. A drag cancels the tap in a scrolling parent.
fun Modifier.touchAction(tap: () -> Unit, hold: (() -> Unit)? = null): Modifier = composed {
    val currentTap = rememberUpdatedState(tap)
    val currentHold = rememberUpdatedState(hold)
    pointerInput(hold != null) {
        detectTapGestures(
            onTap = { currentTap.value() },
            onLongPress = if (hold == null) null else { _ -> currentHold.value?.invoke() }
        )
    }
}
