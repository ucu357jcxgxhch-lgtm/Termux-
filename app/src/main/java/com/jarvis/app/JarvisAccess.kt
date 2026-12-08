package com.jarvis.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

// Android की एक्सेसिबिलिटी सेवा: दूसरे ऐप में लिखना, बटन दबाना, स्क्रॉल करना।
// इसे फ़ोन की "एक्सेसिबिलिटी" सेटिंग में खुद चालू करना पड़ता है (सेटिंग में बटन है)।
class JarvisAccess : AccessibilityService() {

    companion object {
        @Volatile var instance: JarvisAccess? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    // चालू लिखने वाली जगह में और लिखो
    fun typeText(text: String): Boolean {
        val node = focusedEditable() ?: return false
        val old = node.text?.toString() ?: ""
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, old + text)
        return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    // लिखी हुई बात पूरी मिटाओ
    fun clearText(): Boolean {
        val node = focusedEditable() ?: return false
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "")
        return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    // पहली स्क्रॉल होने वाली जगह को नीचे या ऊपर ले जाओ
    fun scroll(down: Boolean): Boolean {
        val root = rootInActiveWindow ?: return false
        val node = findFirst(root) { it.isScrollable } ?: return false
        val action = if (down) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        }
        return node.performAction(action)
    }

    // स्क्रीन पर लिखे नाम वाला बटन दबाओ
    fun clickText(label: String): Boolean {
        if (label.isBlank()) return false
        val root = rootInActiveWindow ?: return false
        val found = root.findAccessibilityNodeInfosByText(label)
        for (n in found) {
            var cur: AccessibilityNodeInfo? = n
            while (cur != null) {
                if (cur.isClickable) return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                cur = cur.parent
            }
        }
        return false
    }

    // विवरण (contentDescription) में लिखे नाम वाला बटन दबाओ (जैसे "Search")
    fun clickDesc(desc: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val n = findFirst(root) { it.contentDescription?.toString()?.contains(desc, true) == true } ?: return false
        var cur: AccessibilityNodeInfo? = n
        while (cur != null) {
            if (cur.isClickable) return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            cur = cur.parent
        }
        return false
    }

    // लिखने वाली जगह पर Enter (खोज शुरू करने के लिए), Android 11 और उससे नए पर
    fun pressEnter(): Boolean {
        if (Build.VERSION.SDK_INT < 30) return false
        val f = focusedEditable() ?: return false
        return f.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
    }

    private fun focusedEditable(): AccessibilityNodeInfo? {
        val root = rootInActiveWindow ?: return null
        val f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (f != null && isEditableNode(f)) return f
        return findFirst(root) { isEditableNode(it) && it.isFocused }
            ?: findFirst(root) { isEditableNode(it) }
    }

    private fun isEditableNode(n: AccessibilityNodeInfo): Boolean {
        return if (Build.VERSION.SDK_INT >= 28) {
            n.isEditable
        } else {
            n.className?.toString()?.contains("EditText") == true
        }
    }

    private fun findFirst(
        root: AccessibilityNodeInfo,
        pred: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        val stack = ArrayList<AccessibilityNodeInfo>()
        stack.add(root)
        var guard = 0
        while (stack.isNotEmpty() && guard < 2000) {
            guard++
            val n = stack.removeAt(stack.size - 1)
            if (pred(n)) return n
            for (i in 0 until n.childCount) {
                val c = n.getChild(i) ?: continue
                stack.add(c)
            }
        }
        return null
    }
}
