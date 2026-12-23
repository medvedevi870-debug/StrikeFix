package com.example.repairjournalcomponose.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize

@Stable
class BoopFacePointerController {
    var pointerRootPosition by mutableStateOf<Offset?>(null)
        private set

    var isPressed by mutableStateOf(false)
        private set

    var lastEventType by mutableStateOf(PointerEventType.Unknown)
        private set

    var lastInteractionMillis by mutableLongStateOf(0L)
        private set

    var tapPulseCounter by mutableLongStateOf(0L)
        private set

    var screenSize by mutableStateOf(IntSize.Zero)
        private set

    private var rootOriginInWindow: Offset = Offset.Zero

    fun updateRootLayout(origin: Offset, size: IntSize) {
        rootOriginInWindow = origin
        screenSize = size
    }

    fun onPointerEvent(localPosition: Offset, pressed: Boolean, type: PointerEventType) {
        pointerRootPosition = rootOriginInWindow + localPosition
        isPressed = pressed
        lastEventType = type
        lastInteractionMillis = System.currentTimeMillis()
        if (type == PointerEventType.Press) {
            tapPulseCounter += 1L
        }
    }
}

val LocalBoopFacePointer = compositionLocalOf { BoopFacePointerController() }

fun Modifier.trackBoopFaceScreenPointer(
    controller: BoopFacePointerController
): Modifier = this
    .onGloballyPositioned { coordinates ->
        controller.updateRootLayout(
            origin = coordinates.positionInRoot(),
            size = coordinates.size
        )
    }
    .pointerInput(controller) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val activeChange = event.changes.firstOrNull { it.pressed }
                    ?: event.changes.firstOrNull()
                if (activeChange != null) {
                    val anyPressed = event.changes.any { it.pressed }
                    controller.onPointerEvent(
                        localPosition = activeChange.position,
                        pressed = anyPressed,
                        type = event.type
                    )
                }
            }
        }
    }
