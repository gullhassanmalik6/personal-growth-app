package com.ghm.personalgrowth

import android.content.Context
import android.text.TextUtils
import android.util.AttributeSet
import android.util.Log
import android.view.Gravity
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.ghm.personalgrowth.model.TimetableEvent

class TimeSlotCell @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : androidx.appcompat.widget.AppCompatTextView(context, attrs, defStyleAttr) {

    private val TAG = "TimeSlotCell"

    init {
        gravity = Gravity.CENTER
        setTextAppearance(androidx.appcompat.R.style.TextAppearance_AppCompat_Small)
        setTextColor(ContextCompat.getColor(context, R.color.iphone_text_black))
        setPadding(8.dpToPx(), 4.dpToPx(), 8.dpToPx(), 4.dpToPx())
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        textSize = 10f // Reduced to fit title and time
        background = ContextCompat.getDrawable(context, R.drawable.table_cell_border)
    }

    fun setEvent(event: TimetableEvent) {
        Log.d(TAG, "setEvent: Setting event ${event.title} for day ${event.day} at ${event.startTime}")
        text = if (event.day.equals("Monday", ignoreCase = true)) {
            event.title
        } else {
            "${event.title}\n${event.startTime}"
        }
        setBackgroundColor(event.color)
        Log.d(TAG, "setEvent: Text set to '$text' for ${event.day}")
    }

    private fun Int.dpToPx(): Int = (this * resources.displayMetrics.density).toInt()
}