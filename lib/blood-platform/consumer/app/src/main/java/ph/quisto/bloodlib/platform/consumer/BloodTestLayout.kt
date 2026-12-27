package ph.quisto.bloodlib.platform.consumer

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.TextView

/**
 * The one layout every Blood test app renders through.
 *
 * A dark oxblood page with three bands:
 *
 * 1. App bar: a header strip with the BLOOD wordmark and the module
 *    name, separated by a red rule. Root top padding clears the
 *    status bar, so the bar never sits under it.
 * 2. Content: the native result in a padded, bordered card, inset
 *    24dp from the screen edges.
 * 3. Navigation bar: a footer strip pinned to the bottom of the
 *    page with the runtime pin, padded clear of the Android
 *    navigation bar.
 *
 * No Material dependency: plain Views only.
 */
object BloodTestLayout {
    fun show(activity: Activity, title: String, result: String) {
        val root = FrameLayout(activity).apply {
            setBackgroundColor(Color.parseColor("#18191D"))
        }

        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(activity, 32), 0, dp(activity, 16))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val appBar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#18191D"))
            setPadding(dp(activity, 24), dp(activity, 14), dp(activity, 24), dp(activity, 14))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val wordmark = TextView(activity).apply {
            text = "BLOOD"
            textSize = 20f
            setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
            setTextColor(Color.parseColor("#D91E2A"))
            gravity = Gravity.CENTER_VERTICAL
        }
        appBar.addView(wordmark)
        appBar.addView(ImageView(activity).apply {
            setImageResource(R.mipmap.ic_launcher_foreground)
            layoutParams = LinearLayout.LayoutParams(dp(activity, 28), dp(activity, 28)).apply {
                leftMargin = dp(activity, 6); rightMargin = dp(activity, 6)
            }
        })
        val appBarTitle = TextView(activity).apply {
            text = "  \u00b7  " + title
            textSize = 16f
            setTypeface(Typeface.MONOSPACE)
            setTextColor(Color.parseColor("#F2F0ED"))
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(activity, 8), 0, 0, 0)
        }
        appBar.addView(appBarTitle)
        content.addView(appBar)

        val rule = View(activity).apply {
            setBackgroundColor(Color.parseColor("#D91E2A"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(activity, 3)
            ).apply { topMargin = dp(activity, 1) }
        }
        content.addView(rule)

        val spacerTop = View(activity).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(activity, 20)
            ).apply { leftMargin = dp(activity, 24); rightMargin = dp(activity, 24) }
        }
        content.addView(spacerTop)

        val card = TextView(activity).apply {
            text = result
            textSize = 16f
            setTypeface(Typeface.MONOSPACE)
            setTextColor(Color.parseColor("#F2F0ED"))
            setBackgroundColor(Color.parseColor("#18191D"))
            setPadding(dp(activity, 20), dp(activity, 18), dp(activity, 20), dp(activity, 18))
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#18191D"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = dp(activity, 24); rightMargin = dp(activity, 24) }
        }
        content.addView(card)

        val spacerMid = View(activity).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(activity, 16)
            ).apply { leftMargin = dp(activity, 24); rightMargin = dp(activity, 24) }
        }
        content.addView(spacerMid)

        val hint = TextView(activity).apply {
            text = "Native result from the Blood cdylib. Traps return zero; callers check blood_last_trap_code()."
            textSize = 12f
            setTypeface(Typeface.MONOSPACE)
            setTextColor(Color.parseColor("#B8B8B8"))
            setPadding(dp(activity, 24), 0, dp(activity, 24), dp(activity, 16))
            gravity = Gravity.START
        }
        content.addView(hint)

        root.addView(content)

        val navBar = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#18191D"))
            setPadding(dp(activity, 24), dp(activity, 16), dp(activity, 24), dp(activity, 16))
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.BOTTOM
                topMargin = dp(activity, 12)
                bottomMargin = dp(activity, 48)
            }
        }
        val navText = TextView(activity).apply {
            text = "BLOOD v0.0.24 \u00b7 android-arm64 \u00b7 NDK API 28+"
            textSize = 12f
            setTypeface(Typeface.MONOSPACE)
            setTextColor(Color.parseColor("#D91E2A"))
            gravity = Gravity.CENTER
        }
        navBar.addView(navText)
        root.addView(navBar)

        activity.setContentView(root)
    }

    private fun dp(activity: Activity, value: Int): Int =
        (value * activity.resources.displayMetrics.density + 0.5f).toInt()
}
