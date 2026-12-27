package net.msalt.onboarding

import android.content.Context
import android.text.Layout
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 글자를 먼저 배치하고 남은 높이만큼만 이미지를 보여 주는 온보딩 페이지입니다.
 *
 * `fillViewport`를 켠 스크롤 뷰 안에서 씁니다. 스크롤 뷰는 먼저 높이 제한 없이 측정하고,
 * 글자가 화면에 다 들어갈 때만 화면 높이로 다시 측정합니다. 따라서 높이가 정해진 측정에서만
 * 이미지를 키우고, 글자가 넘치면 이미지 없이 글자만 스크롤합니다.
 */
internal class OnboardingPageLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private val imageMaxSize = resources.getDimensionPixelSize(R.dimen.onboarding_image_max_width)
    private val imageMinSize = resources.getDimensionPixelSize(R.dimen.onboarding_image_min_size)
    private val imageSpacing = resources.getDimensionPixelSize(R.dimen.onboarding_image_spacing)

    private lateinit var image: View
    private lateinit var title: TextView
    private lateinit var description: TextView

    override fun onFinishInflate() {
        super.onFinishInflate()
        image = findViewById(R.id.imageOnboarding)
        title = findViewById(R.id.textTitle)
        description = findViewById(R.id.textDescription)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val contentWidth = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        hyphenateTitleIfNeeded(contentWidth)
        resizeImage(imageSizeFor(contentWidth, widthMeasureSpec, heightMeasureSpec))
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        // GONE은 레이아웃을 다시 요청하므로 쓰지 않습니다. 크기와 여백은 이미 0입니다.
        image.visibility = if (image.height > 0) View.VISIBLE else View.INVISIBLE
    }

    /** 한 줄보다 긴 단어가 있을 때만 켜서, 들어가는 제목의 줄바꿈은 바꾸지 않습니다. */
    private fun hyphenateTitleIfNeeded(contentWidth: Int) {
        val frequency = if (title.fitsWordsIn(minOf(contentWidth, title.maxWidth))) {
            Layout.HYPHENATION_FREQUENCY_NONE
        } else {
            Layout.HYPHENATION_FREQUENCY_NORMAL
        }
        if (title.hyphenationFrequency != frequency) title.hyphenationFrequency = frequency
    }

    private fun imageSizeFor(contentWidth: Int, widthSpec: Int, heightSpec: Int): Int {
        if (MeasureSpec.getMode(heightSpec) != MeasureSpec.EXACTLY) return 0
        val textHeight = listOf(title, description).sumOf { text ->
            measureChildWithMargins(text, widthSpec, 0, UNLIMITED_HEIGHT, 0)
            val params = text.layoutParams as LayoutParams
            text.measuredHeight + params.topMargin + params.bottomMargin
        }
        val available =
            MeasureSpec.getSize(heightSpec) - paddingTop - paddingBottom - textHeight - imageSpacing
        return minOf(contentWidth, imageMaxSize, available).takeIf { it >= imageMinSize } ?: 0
    }

    private fun resizeImage(size: Int) {
        val params = image.layoutParams as LayoutParams
        params.width = size
        params.height = size
        params.bottomMargin = if (size > 0) imageSpacing else 0
    }

    private companion object {
        val UNLIMITED_HEIGHT = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
    }
}
