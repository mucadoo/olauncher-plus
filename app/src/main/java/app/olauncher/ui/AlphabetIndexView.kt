package app.olauncher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import app.olauncher.R
import app.olauncher.helper.getColorFromAttr

class AlphabetIndexView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private val letters = ('A'..'Z').toList()
    var onLetterSelected: ((Char) -> Unit)? = null
    private var lastLetter: Char? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColorFromAttr(R.attr.primaryColorTrans50)
        textAlign = Paint.Align.CENTER
        textSize = 11f * resources.displayMetrics.density * resources.configuration.fontScale
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (height <= 0 || letters.isEmpty()) return
        val itemHeight = height.toFloat() / letters.size
        val centerX = width / 2f
        val textOffset = (paint.descent() + paint.ascent()) / 2f
        letters.forEachIndexed { index, letter ->
            val y = itemHeight * index + itemHeight / 2f - textOffset
            canvas.drawText(letter.toString(), centerX, y, paint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val index = ((event.y / height) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                val letter = letters[index]
                if (letter != lastLetter) {
                    lastLetter = letter
                    onLetterSelected?.invoke(letter)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                lastLetter = null
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
