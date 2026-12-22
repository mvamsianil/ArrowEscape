package com.arrowescape.game

import android.content.Context
import android.graphics.Rect
import android.graphics.RectF
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider

/** Something on the canvas that a screen reader can focus. */
class A11yItem(
    val id: Int,
    val label: String,
    val bounds: RectF,
    val clickable: Boolean = true,
    val enabled: Boolean = true
)

/**
 * Describes the canvas-drawn game to TalkBack and Switch Access as a set of virtual views.
 * Activating one is the same as tapping the centre of its bounds.
 */
class GameAccessibility(
    private val view: View,
    private val items: () -> List<A11yItem>,
    private val tap: (Float, Float) -> Unit
) : AccessibilityNodeProvider() {

    private val manager = view.context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    private var focused: A11yItem? = null
    private var hovered: A11yItem? = null

    override fun createAccessibilityNodeInfo(virtualViewId: Int): AccessibilityNodeInfo? {
        if (virtualViewId == HOST_VIEW_ID) {
            @Suppress("DEPRECATION")
            val host = AccessibilityNodeInfo.obtain(view)
            view.onInitializeAccessibilityNodeInfo(host)
            items().forEach { host.addChild(view, it.id) }
            return host
        }
        val item = find(virtualViewId) ?: return null
        @Suppress("DEPRECATION")
        val info = AccessibilityNodeInfo.obtain(view, item.id)
        info.setParent(view)
        info.packageName = view.context.packageName
        info.className = className(item)
        info.contentDescription = item.label
        info.isEnabled = item.enabled
        info.isFocusable = true
        info.isVisibleToUser = view.isShown

        val r = Rect()
        item.bounds.roundOut(r)
        @Suppress("DEPRECATION")
        info.setBoundsInParent(r)
        val origin = IntArray(2)
        view.getLocationOnScreen(origin)
        r.offset(origin[0], origin[1])
        info.setBoundsInScreen(r)

        val isFocused = focused?.id == item.id
        info.isAccessibilityFocused = isFocused
        info.addAction(
            if (isFocused) AccessibilityNodeInfo.AccessibilityAction.ACTION_CLEAR_ACCESSIBILITY_FOCUS
            else AccessibilityNodeInfo.AccessibilityAction.ACTION_ACCESSIBILITY_FOCUS
        )
        if (item.clickable) {
            info.isClickable = true
            if (item.enabled) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK)
        }
        return info
    }

    override fun performAction(virtualViewId: Int, action: Int, arguments: Bundle?): Boolean {
        if (virtualViewId == HOST_VIEW_ID) return view.performAccessibilityAction(action, arguments)
        val item = find(virtualViewId) ?: return false
        return when (action) {
            AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS -> {
                if (focused?.id == item.id) return false
                focused?.let { send(it, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED) }
                focused = item
                send(item, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED)
                true
            }
            AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS -> {
                if (focused?.id != item.id) return false
                focused = null
                send(item, AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED)
                true
            }
            AccessibilityNodeInfo.ACTION_CLICK -> {
                if (!item.clickable || !item.enabled) return false
                send(item, AccessibilityEvent.TYPE_VIEW_CLICKED)
                tap(item.bounds.centerX(), item.bounds.centerY())
                true
            }
            else -> false
        }
    }

    /** Explore-by-touch: reports the item under the finger. Returns true when handled. */
    fun onHover(e: MotionEvent): Boolean {
        if (!manager.isEnabled || !manager.isTouchExplorationEnabled) return false
        val item = if (e.actionMasked == MotionEvent.ACTION_HOVER_EXIT) null
        else items().lastOrNull { it.bounds.contains(e.x, e.y) }
        if (item?.id != hovered?.id) {
            val old = hovered
            hovered = item
            item?.let { send(it, AccessibilityEvent.TYPE_VIEW_HOVER_ENTER) }
            old?.let { send(it, AccessibilityEvent.TYPE_VIEW_HOVER_EXIT) }
        }
        return true
    }

    /** Call after anything on screen changed. */
    @Suppress("DEPRECATION")
    fun contentChanged() {
        if (!manager.isEnabled) return
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
        view.onInitializeAccessibilityEvent(event)
        event.contentChangeTypes = AccessibilityEvent.CONTENT_CHANGE_TYPE_SUBTREE
        event.setSource(view)
        view.parent?.requestSendAccessibilityEvent(view, event)

        // If the focused item is gone (an arrow escaped, a menu closed), move to the nearest one
        // so the player keeps their place on the board.
        val old = focused ?: return
        val now = items()
        if (now.any { it.id == old.id }) return
        focused = null
        now.minByOrNull {
            val dx = it.bounds.centerX() - old.bounds.centerX()
            val dy = it.bounds.centerY() - old.bounds.centerY()
            dx * dx + dy * dy
        }?.let { performAction(it.id, AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null) }
    }

    private fun find(id: Int) = items().firstOrNull { it.id == id }

    private fun className(item: A11yItem) =
        if (item.clickable) "android.widget.Button" else "android.widget.TextView"

    @Suppress("DEPRECATION")
    private fun send(item: A11yItem, type: Int) {
        if (!manager.isEnabled) return
        val event = AccessibilityEvent.obtain(type)
        event.packageName = view.context.packageName
        event.className = className(item)
        event.contentDescription = item.label
        event.isEnabled = item.enabled
        event.setSource(view, item.id)
        view.parent?.requestSendAccessibilityEvent(view, event)
    }
}
