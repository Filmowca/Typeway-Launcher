package com.typeway.launcher.ui.system

import android.content.Context
import android.util.AttributeSet
import android.view.KeyEvent
import android.widget.FrameLayout

/**
 * Root content wrapper that can observe Back key events before the IME consumes them
 * (relevant on API 26–32, where `OnBackInvokedDispatcher.PRIORITY_OVERLAY` is unavailable).
 *
 * It only consumes a Back press when [canInterceptPreImeBack] returns true, which Typeway limits
 * to the Home screen while the keyboard is locked open. Otherwise events flow to the IME/system
 * exactly as normal.
 */
class BackInterceptLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    /** Returns true when this wrapper should consume the Back key event before the IME. */
    var canInterceptPreImeBack: (() -> Boolean)? = null

    /** Invoked once on the matching ACTION_UP when the event is intercepted. */
    var onPreImeBack: (() -> Unit)? = null

    override fun dispatchKeyEventPreIme(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK &&
            canInterceptPreImeBack?.invoke() == true
        ) {
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
                onPreImeBack?.invoke()
            }
            // Consume both ACTION_DOWN and ACTION_UP so the IME never sees the Back press.
            return true
        }
        return super.dispatchKeyEventPreIme(event)
    }
}
