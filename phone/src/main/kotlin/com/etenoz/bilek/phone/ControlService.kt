package com.etenoz.bilek.phone

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.etenoz.bilek.protocol.*

class ControlService: AccessibilityService() {
    companion object { var connected:ControlService? = null
        private set
    }
    override fun onServiceConnected() { connected = this }
    override fun onDestroy() {
        if (connected === this) connected = null
        super.onDestroy()
    }
    override fun onInterrupt() {}
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    fun applyCommand(c:Command, h:Hello) {
        if (c is Back) {
            performGlobalAction(GLOBAL_ACTION_BACK)
            return
        }
        val path = Path()
        val duration = when(c) {
            is Tap -> {
                path.moveTo(pixel(c.x,h.width),pixel(c.y,h.height))
                60L
            }
            is Swipe -> {
                path.moveTo(pixel(c.x,h.width),pixel(c.y,h.height))
                path.lineTo(pixel(c.u,h.width),pixel(c.v,h.height))
                c.ms.toLong()
            }
            else -> return
        }
        dispatchGesture(GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path,0,duration)).build(),null,null)
    }
}
