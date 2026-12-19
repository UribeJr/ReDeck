package org.redeck

import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import kotlin.math.abs

enum class Press {
    Left, Right, Up, Down, A, B, X, Y, Previous, Next, Start, Enter, Back;
    val direction get() = this in Left..Down
}

fun direction(x: Float, y: Float): Press? = when {
    maxOf(abs(x), abs(y)) < .52f -> null
    abs(x) > abs(y) -> if (x < 0) Press.Left else Press.Right
    else -> if (y < 0) Press.Up else Press.Down
}

class Controls {
    var handle: (Press) -> Unit = {}
    private val timer = Handler(Looper.getMainLooper())
    private var held: Press? = null
    private val repeat = object : Runnable {
        override fun run() {
            val key = held ?: return
            handle(key)
            timer.postDelayed(this, 105)
        }
    }

    fun stop() {
        timer.removeCallbacks(repeat)
        held = null
    }

    fun motion(event: MotionEvent): Boolean {
        if (!event.isFromSource(InputDevice.SOURCE_JOYSTICK) || event.action != MotionEvent.ACTION_MOVE) return false
        val key = direction(event.getAxisValue(MotionEvent.AXIS_HAT_X), event.getAxisValue(MotionEvent.AXIS_HAT_Y))
            ?: direction(event.x, event.y)
        if (key != held) {
            stop()
            if (key != null) {
                held = key
                handle(key)
                timer.postDelayed(repeat, 340)
            }
        }
        return true
    }

    fun key(event: KeyEvent): Boolean {
        val key = when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> Press.Left
            KeyEvent.KEYCODE_DPAD_RIGHT -> Press.Right
            KeyEvent.KEYCODE_DPAD_UP -> Press.Up
            KeyEvent.KEYCODE_DPAD_DOWN -> Press.Down
            KeyEvent.KEYCODE_BUTTON_A -> Press.A
            KeyEvent.KEYCODE_BUTTON_B -> Press.B
            KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_X -> Press.X
            KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_Y -> Press.Y
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_PAGE_UP -> Press.Previous
            KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_PAGE_DOWN -> Press.Next
            KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_MENU -> Press.Start
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> Press.Enter
            KeyEvent.KEYCODE_ESCAPE -> Press.Back
            else -> return false
        }
        if (event.action == KeyEvent.ACTION_DOWN && (event.repeatCount == 0 || key.direction)) handle(key)
        return true
    }
}
