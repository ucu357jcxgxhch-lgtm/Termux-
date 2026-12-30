package com.jarvis.app

import com.openring.core.ActionExecutor
import com.openring.core.SensitiveFilter
import com.openring.core.ViewTreeParser
import com.openring.core.model.ActionResult
import com.openring.core.model.ViewNode

/** Reuses Maya's existing JarvisAccess service; never registers a second accessibility service. */
class OpenRingMayaBridge(private val service: JarvisAccess) {
    private val parser = ViewTreeParser(service)
    private val actions = ActionExecutor(service)

    fun snapshot(): ViewNode? = parser.parseFromWindow()?.let(SensitiveFilter::filter)

    fun visibleText(maxChars: Int = 6000): String {
        val out = StringBuilder()
        fun walk(node: ViewNode) {
            if (out.length >= maxChars) return
            (node.text?.takeIf { it.isNotBlank() } ?: node.contentDesc?.takeIf { it.isNotBlank() })
                ?.let { out.append(it).append('\n') }
            node.children.forEach(::walk)
        }
        snapshot()?.let(::walk)
        return out.toString().take(maxChars)
    }

    fun clickText(text: String, exact: Boolean = false): Boolean =
        actions.clickByText(text, if (exact) "exact" else "contains", snapshot()) is ActionResult.Ok
    fun typeFocused(text: String): Boolean = actions.inputTextToFocused(text) is ActionResult.Ok
    fun swipe(direction: String, distance: Int = 420): Boolean = actions.swipe(direction, distance) is ActionResult.Ok
    fun back(): Boolean = actions.back() is ActionResult.Ok
    fun home(): Boolean = actions.home() is ActionResult.Ok
}
