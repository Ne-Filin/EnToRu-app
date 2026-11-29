package app.entoru.driveprototype

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.ScrollView
import kotlin.math.abs
import kotlin.math.max

/** A bottom sheet which can be scrolled, or dismissed by pulling down from its top. */
class ReaderBottomSheet(private val activity: Activity, content: View) {
    val dialog = Dialog(activity)
    private val container = DismissScrollView()

    init {
        container.isFillViewport = false
        container.isVerticalScrollBarEnabled = true
        container.addView(content)
        dialog.setContentView(container)
        dialog.window?.apply {
            AppMotion.dialog(this, sheet = true)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(.5f); addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setGravity(Gravity.BOTTOM)
            setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT)
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        }
    }

    fun show() {
        dialog.show()
        dialog.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT)
    }

    private inner class DismissScrollView : ScrollView(activity) {
        private var startX = 0f
        private var startY = 0f
        private var dragging = false
        private val slop = ViewConfiguration.get(activity).scaledTouchSlop
        private val threshold = 80f * resources.displayMetrics.density

        override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { startX = event.rawX; startY = event.rawY; dragging = false }
                MotionEvent.ACTION_MOVE -> {
                    if (canScrollVertically(-1)) { startX = event.rawX; startY = event.rawY }
                    val dy = event.rawY - startY
                    if (!canScrollVertically(-1) && dy > slop && dy > abs(event.rawX - startX) * 1.2f) {
                        dragging = true
                        parent?.requestDisallowInterceptTouchEvent(true)
                        return true
                    }
                }
            }
            return super.onInterceptTouchEvent(event)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { startX = event.rawX; startY = event.rawY; dragging = false }
                MotionEvent.ACTION_MOVE -> {
                    if (!dragging && canScrollVertically(-1)) { startX = event.rawX; startY = event.rawY }
                    val dy = event.rawY - startY
                    if (!dragging && !canScrollVertically(-1) && dy > slop && dy > abs(event.rawX - startX) * 1.2f) dragging = true
                    if (dragging) { translationY = max(0f, dy - slop); return true }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dragging) {
                    if (event.actionMasked == MotionEvent.ACTION_UP && translationY >= threshold) dialog.dismiss()
                    else if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
                        animate().translationY(0f).setDuration(180).setInterpolator(AppMotion.settle).start()
                    } else translationY = 0f
                    dragging = false
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }
}
