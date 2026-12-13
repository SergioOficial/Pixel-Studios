package com.sergiodev.adopets

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/** Lee etiquetas y límites visibles localmente. Nunca transmite contenido de pantalla. */
class PetScreenAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val prefs = getSharedPreferences("adopets_settings", MODE_PRIVATE)
        if (!prefs.getBoolean("screen_accessibility_enabled", false)) return
        val root = rootInActiveWindow ?: return
        val target = findUsefulTarget(root)
        if (target != null) {
            val bounds = Rect()
            target.getBoundsInScreen(bounds)
            if (bounds.width() > 0 && bounds.height() > 0) {
                prefs.edit().putFloat("screen_target_x", bounds.exactCenterX())
                    .putFloat("screen_target_y", bounds.top.toFloat())
                    .putBoolean("screen_target_valid", true).apply()
            }
            target.recycle()
        }
        root.recycle()
    }

    private fun findUsefulTarget(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(AccessibilityNodeInfo.obtain(root))
        var best: AccessibilityNodeInfo? = null
        var bestScore = -1
        var visited = 0
        while (queue.isNotEmpty() && visited++ < 160) {
            val node = queue.removeFirst()
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            val visible = node.isVisibleToUser && bounds.width() > 0 && bounds.height() > 0
            val score = when {
                visible && node.isEditable -> 100
                visible && node.isClickable && (!node.text.isNullOrBlank() || !node.contentDescription.isNullOrBlank()) -> 70
                else -> -1
            }
            if (score > bestScore) {
                best?.recycle()
                best = AccessibilityNodeInfo.obtain(node)
                bestScore = score
            }
            for (i in 0 until node.childCount) node.getChild(i)?.let(queue::add)
            node.recycle()
        }
        queue.forEach { it.recycle() }
        return best
    }

    override fun onInterrupt() = Unit
    override fun onServiceConnected() {
        getSharedPreferences("adopets_settings", MODE_PRIVATE).edit().putBoolean("screen_accessibility_enabled", true).apply()
    }
    override fun onDestroy() {
        getSharedPreferences("adopets_settings", MODE_PRIVATE).edit()
            .putBoolean("screen_accessibility_enabled", false)
            .putBoolean("screen_target_valid", false).apply()
        super.onDestroy()
    }
}
