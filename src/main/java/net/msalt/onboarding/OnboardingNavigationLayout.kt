package net.msalt.onboarding

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.TextView

/**
 * 건너뛰기 · 점 표시 · 다음을 글자 폭에 맞춰 배치합니다.
 *
 * 한 줄 3등분에 두 버튼의 단어가 모두 들어가면 한 줄로 둡니다. 들어가지 않으면 점 표시를 위로
 * 올려 두 버튼이 폭을 반씩 쓰고, 그래도 부족하면 두 버튼을 세로로 쌓습니다.
 */
internal class OnboardingNavigationLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    private enum class Arrangement { ONE_ROW, TWO_ROWS, STACKED }

    private val spacing = resources.getDimensionPixelSize(R.dimen.onboarding_navigation_spacing)
    private var arrangement = Arrangement.ONE_ROW

    private lateinit var skip: TextView
    private lateinit var indicator: View
    private lateinit var next: TextView

    override fun onFinishInflate() {
        super.onFinishInflate()
        skip = findViewById(R.id.buttonSkip)
        indicator = findViewById(R.id.layoutIndicator)
        next = findViewById(R.id.buttonNext)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        arrangement = when {
            buttonsFitIn(width / 3) -> Arrangement.ONE_ROW
            buttonsFitIn(width / 2) -> Arrangement.TWO_ROWS
            else -> Arrangement.STACKED
        }
        val height = when (arrangement) {
            Arrangement.ONE_ROW -> {
                val side = width / 3
                skip.measureWidth(side)
                next.measureWidth(side)
                indicator.measureWidth(width - side * 2)
                maxOf(skip.measuredHeight, indicator.measuredHeight, next.measuredHeight)
            }
            Arrangement.TWO_ROWS -> {
                indicator.measureWidth(width)
                skip.measureWidth(width / 2)
                next.measureWidth(width / 2)
                indicator.measuredHeight + spacing + maxOf(skip.measuredHeight, next.measuredHeight)
            }
            Arrangement.STACKED -> {
                indicator.measureWidth(width)
                skip.measureWidth(width)
                next.measureWidth(width)
                indicator.measuredHeight + spacing + next.measuredHeight + skip.measuredHeight
            }
        }
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val buttonsTop = indicator.measuredHeight + spacing
        when (arrangement) {
            Arrangement.ONE_ROW -> {
                skip.place(0, 0)
                indicator.place(skip.measuredWidth, 0)
                next.place(width - next.measuredWidth, 0)
            }
            Arrangement.TWO_ROWS -> {
                indicator.place(0, 0)
                skip.place(0, buttonsTop)
                next.place(width - next.measuredWidth, buttonsTop)
            }
            Arrangement.STACKED -> {
                indicator.place(0, 0)
                next.place(0, buttonsTop)
                skip.place(0, buttonsTop + next.measuredHeight)
            }
        }
    }

    private fun buttonsFitIn(width: Int) = skip.fitsWordsIn(width) && next.fitsWordsIn(width)

    private fun View.measureWidth(width: Int) = measure(
        MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
    )

    private fun View.place(start: Int, top: Int) {
        val parentWidth = this@OnboardingNavigationLayout.width
        val isRtl = this@OnboardingNavigationLayout.layoutDirection == LAYOUT_DIRECTION_RTL
        val left = if (isRtl) parentWidth - start - measuredWidth else start
        layout(left, top, left + measuredWidth, top + measuredHeight)
    }
}
