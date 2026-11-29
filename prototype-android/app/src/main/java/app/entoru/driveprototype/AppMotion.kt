package app.entoru.driveprototype

import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.view.Window
import android.view.animation.PathInterpolator

internal object AppMotion {
    val settle = PathInterpolator(.2f, 0f, 0f, 1f)

    fun enter(view: View, horizontalDp: Int = 0, verticalDp: Int = 0) {
        if (!ValueAnimator.areAnimatorsEnabled()) return
        val density = view.resources.displayMetrics.density
        val layoutDirection = if (view.layoutDirection == View.LAYOUT_DIRECTION_RTL) -1 else 1
        view.animate().cancel()
        view.alpha = .45f
        view.translationX = horizontalDp * density * layoutDirection
        view.translationY = verticalDp * density
        view.animate().alpha(1f).translationX(0f).translationY(0f)
            .setDuration(220).setInterpolator(settle).start()
    }

    fun dialog(window: Window, sheet: Boolean = false) {
        window.setWindowAnimations(when {
            !ValueAnimator.areAnimatorsEnabled() -> 0
            sheet -> R.style.ReaderSheetMotion
            else -> R.style.CenterDialogMotion
        })
    }
}

internal fun View.pressFeedback(ink: Int) {
    val mask = background?.constantState?.newDrawable(resources)?.mutate() ?: return
    foreground = RippleDrawable(ColorStateList.valueOf((ink and 0xffffff) or 0x29000000), null, mask)
}
