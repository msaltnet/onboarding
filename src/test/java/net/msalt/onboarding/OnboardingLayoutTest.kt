package net.msalt.onboarding

import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.text.Layout
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager2.widget.ViewPager2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController

/** 언어·글꼴 크기·화면 크기를 바꿔도 온보딩의 글자와 버튼을 모두 쓸 수 있는지 확인합니다. */
@RunWith(RobolectricTestRunner::class)
class OnboardingLayoutTest {

    @Test
    fun pageTextIsNeverClipped() = forEachCondition { activity, condition ->
        PAGES.indices.forEach { page ->
            activity.showPage(page)
            val root = activity.page(page)
            val title = root.findViewById<TextView>(R.id.textTitle)
            val description = root.findViewById<TextView>(R.id.textDescription)
            listOf(title, description).forEach { text ->
                val name = "$condition page=$page ${text.resources.getResourceEntryName(text.id)}"
                assertTrue("$name: 글자가 뷰보다 큼", text.height >= text.layout.height)
                assertTrue("$name: 스크롤로도 닿지 않음", text.isReachableIn(root))
            }
            assertTrue("$condition page=$page: 제목과 설명이 겹침", title.bottom <= description.top)
        }
    }

    @Test
    fun imageIsRecognizableOrHidden() = forEachCondition { activity, condition ->
        PAGES.indices.forEach { page ->
            activity.showPage(page)
            val image = activity.page(page).findViewById<View>(R.id.imageOnboarding)
            if (image.visibility == View.VISIBLE) {
                assertTrue(
                    "$condition page=$page: 이미지 높이 ${image.height}px",
                    image.height >= activity.dp(MIN_IMAGE_DP)
                )
            } else {
                val margin = (image.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin
                assertEquals("$condition page=$page: 숨긴 이미지의 자리", 0, image.height + margin)
            }
        }
    }

    @Test
    fun defaultFontKeepsFullWidthImageAndOneRow() = listOf("en", "ko").forEach { language ->
        withActivity("$language-w360dp-h800dp-port-xhdpi", 1f) { activity ->
            val image = activity.page(0).findViewById<View>(R.id.imageOnboarding)
            assertEquals(View.VISIBLE, image.visibility)
            assertEquals(activity.dp(296), image.width)
            assertEquals(activity.dp(296), image.height)
            assertEquals(activity.boundsOf(R.id.buttonSkip).top, activity.boundsOf(R.id.buttonNext).top)
            assertEquals(activity.boundsOf(R.id.buttonSkip).top, activity.boundsOf(R.id.layoutIndicator).top)
            activity.showPage(PAGES.lastIndex)
            assertEquals(activity.dp(296), activity.boundsOf(R.id.buttonWebsiteDetails).width())
        }
    }

    @Test
    fun buttonLabelsBreakOnlyBetweenWordsAndStayOnScreen() = forEachCondition { activity, condition ->
        activity.showPage(0)
        activity.assertUsable(condition, R.id.buttonSkip, R.id.buttonNext)
        activity.showPage(PAGES.lastIndex)
        activity.assertUsable(condition, R.id.buttonGetStarted, R.id.buttonWebsiteDetails)
    }

    @Test
    fun wideLowScreenKeepsTextAndButtonsUsable() {
        listOf("en", "de", "ru", "pl").forEach { language ->
            FONT_SCALES.forEach { scale ->
                withActivity("$language-w800dp-h360dp-land-xhdpi", scale) { activity ->
                    val condition = "$language x$scale land"
                    activity.showPage(1)
                    val root = activity.page(1)
                    val description = root.findViewById<TextView>(R.id.textDescription)
                    assertTrue(condition, description.height >= description.layout.height)
                    assertTrue(condition, description.isReachableIn(root))
                    activity.assertUsable(condition, R.id.buttonSkip, R.id.buttonNext)
                    activity.showPage(PAGES.lastIndex)
                    activity.assertUsable(condition, R.id.buttonGetStarted, R.id.buttonWebsiteDetails)
                }
            }
        }
    }

    @Test
    fun navigationMovesFromOneRowToTwoRowsToStackedOnlyWhenNeeded() {
        fun check(language: String, scale: Float, expected: String) =
            withActivity("$language-$SMALL_SCREEN", scale) { activity ->
                val skip = activity.boundsOf(R.id.buttonSkip)
                val next = activity.boundsOf(R.id.buttonNext)
                val dots = activity.boundsOf(R.id.layoutIndicator)
                val actual = when {
                    next.bottom <= skip.top -> "stacked"
                    dots.bottom <= skip.top -> "two rows"
                    else -> "one row"
                }
                assertEquals("$language x$scale", expected, actual)
            }
        check("en", 1f, "one row")
        check("ko", 1f, "one row")
        check("ru", 1f, "two rows")
        check("in", 1f, "two rows")
        check("de", 2f, "stacked")
    }

    /** Robolectric에는 하이픈 사전이 없어 실제 하이픈 표시는 기기에서 확인합니다. */
    @Test
    fun titleIsHyphenatedOnlyWhenAWordIsWiderThanTheLine() {
        fun frequencyAt(scale: Float): Int {
            var frequency = -1
            withActivity("de-$SMALL_SCREEN", scale) { activity ->
                activity.showPage(LONG_WORD_PAGE)
                frequency = activity.page(LONG_WORD_PAGE)
                    .findViewById<TextView>(R.id.textTitle).hyphenationFrequency
            }
            return frequency
        }
        assertEquals(Layout.HYPHENATION_FREQUENCY_NONE, frequencyAt(1f))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            assertEquals(Layout.HYPHENATION_FREQUENCY_NORMAL, frequencyAt(1.3f))
        }
        assertEquals(Layout.HYPHENATION_FREQUENCY_NORMAL, frequencyAt(2f))
    }

    @Test
    fun statusBarInsetKeepsTextInPlaceAndOutOfTheScrollArea() =
        withActivity("en-$SMALL_SCREEN", 2f) { activity ->
            activity.showPage(1)
            val scroll = activity.page(1)
            val content = scroll.findViewById<View>(R.id.layoutOnboardingPage)
            val pagePadding = content.paddingTop
            val statusBar = activity.dp(24)
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.systemBars(), Insets.of(0, statusBar, 0, 0))
                .build()

            ViewCompat.dispatchApplyWindowInsets(scroll, insets)
            idle()

            assertEquals(statusBar, scroll.paddingTop)
            assertTrue((scroll as ViewGroup).clipToPadding)
            assertEquals(pagePadding, scroll.paddingTop + content.paddingTop)
        }

    @Test
    fun withoutWebsiteOnlyGetStartedIsShown() =
        withActivity("en-$SMALL_SCREEN", 1f, detailUrl = null) { activity ->
            activity.showPage(PAGES.lastIndex)
            assertEquals(View.GONE, activity.findViewById<View>(R.id.buttonWebsiteDetails).visibility)
            val buttons = activity.findViewById<View>(R.id.layoutButtons)
            val getStarted = activity.findViewById<View>(R.id.buttonGetStarted)
            assertEquals(
                getStarted.height + buttons.paddingTop + buttons.paddingBottom,
                buttons.height
            )
        }

    @Test
    fun recreationKeepsPageAndItsButtons() {
        val controller = launch("en-$SMALL_SCREEN", 1f, "https://example.com")
        controller.get().showPage(PAGES.lastIndex)
        val state = Bundle()
        controller.saveInstanceState(state).pause().stop().destroy()

        RuntimeEnvironment.setFontScale(2f)
        val restored = Robolectric.buildActivity(OnboardingActivity::class.java, controller.intent)
        restored.get().setTheme(THEME)
        restored.create(state).start().restoreInstanceState(state).resume().visible()
        idle()

        val activity = restored.get()
        assertEquals(
            PAGES.lastIndex,
            activity.findViewById<ViewPager2>(R.id.viewPagerOnboarding).currentItem
        )
        activity.assertUsable("recreated", R.id.buttonGetStarted, R.id.buttonWebsiteDetails)
        restored.pause().stop().destroy()
    }

    @Test
    fun buttonsStillNavigateAndFinish() = withActivity("ru-$SMALL_SCREEN", 2f) { activity ->
        OnboardingManager.resetOnboarding(activity)
        val pager = activity.findViewById<ViewPager2>(R.id.viewPagerOnboarding)
        activity.findViewById<View>(R.id.buttonNext).performClick()
        idle()
        assertEquals(1, pager.currentItem)
        assertFalse(OnboardingManager.isOnboardingCompleted(activity))
        activity.findViewById<View>(R.id.buttonSkip).performClick()
        assertTrue(OnboardingManager.isOnboardingCompleted(activity))
        assertTrue(activity.isFinishing)
    }

    private fun forEachCondition(check: (OnboardingActivity, String) -> Unit) {
        LANGUAGES.forEach { language ->
            FONT_SCALES.forEach { scale ->
                withActivity("$language-$SMALL_SCREEN", scale) { check(it, "$language x$scale") }
            }
        }
    }

    private fun withActivity(
        qualifiers: String,
        fontScale: Float,
        detailUrl: String? = "https://example.com",
        check: (OnboardingActivity) -> Unit
    ) {
        val controller = launch(qualifiers, fontScale, detailUrl)
        check(controller.get())
        controller.pause().stop().destroy()
    }

    private fun launch(
        qualifiers: String,
        fontScale: Float,
        detailUrl: String?
    ): ActivityController<OnboardingActivity> {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
        val intent = Intent(RuntimeEnvironment.getApplication(), OnboardingActivity::class.java)
            .putExtra("extra_image_res", PAGES.map { it.imageRes }.toIntArray())
            .putExtra("extra_titles", PAGES.map { it.title }.toTypedArray())
            .putExtra("extra_descriptions", PAGES.map { it.description }.toTypedArray())
            .putExtra("extra_detail_url", detailUrl)
        val controller = Robolectric.buildActivity(OnboardingActivity::class.java, intent)
        controller.get().setTheme(THEME)
        controller.setup()
        idle()
        return controller
    }

    private fun OnboardingActivity.showPage(index: Int) {
        findViewById<ViewPager2>(R.id.viewPagerOnboarding).setCurrentItem(index, false)
        idle()
    }

    private fun OnboardingActivity.page(index: Int): View =
        supportFragmentManager.fragments.filterIsInstance<OnboardingPageFragment>()
            .first { it.requireArguments().getString("title") == PAGES[index].title }
            .requireView()

    private fun OnboardingActivity.assertUsable(condition: String, vararg buttonIds: Int) {
        val screen = findViewById<View>(android.R.id.content).let { Rect(0, 0, it.width, it.height) }
        buttonIds.forEach { id ->
            val button = findViewById<TextView>(id)
            val name = "$condition ${resources.getResourceEntryName(id)} '${button.text}'"
            assertEquals(name, View.VISIBLE, button.visibility)
            assertTrue("$name: 화면 밖 ${boundsOf(id)}", screen.contains(boundsOf(id)))
            assertTrue("$name: 높이 ${button.height}px", button.height >= dp(48))
            val space = button.height - button.compoundPaddingTop - button.compoundPaddingBottom
            assertTrue("$name: 글자가 버튼보다 큼", space >= button.layout.height)
            val shown = button.layout.text
            for (line in 0 until button.layout.lineCount - 1) {
                val end = button.layout.getLineEnd(line)
                assertTrue("$name: 단어 중간 줄바꿈", shown[end - 1].isWhitespace())
            }
        }
    }

    private fun OnboardingActivity.boundsOf(id: Int): Rect {
        val view = findViewById<View>(id)
        return Rect(0, 0, view.width, view.height).also {
            findViewById<ViewGroup>(android.R.id.content).offsetDescendantRectToMyCoords(view, it)
        }
    }

    /** 페이지 안에 있거나, 세로 스크롤 범위 안에 있으면 볼 수 있는 글자입니다. */
    private fun View.isReachableIn(page: View): Boolean {
        val bounds = Rect(0, 0, width, height)
        (page as ViewGroup).offsetDescendantRectToMyCoords(this, bounds)
        page.scrollTo(0, Int.MAX_VALUE / 2)
        val scrollRange = page.scrollY
        page.scrollTo(0, 0)
        return bounds.top >= 0 && bounds.bottom <= page.height + scrollRange
    }

    private fun View.dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun OnboardingActivity.dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val THEME = com.google.android.material.R.style.Theme_MaterialComponents_DayNight_NoActionBar
        const val SMALL_SCREEN = "w360dp-h640dp-port-xhdpi"
        const val MIN_IMAGE_DP = 96
        const val LONG_WORD_PAGE = 2
        val FONT_SCALES = listOf(1f, 1.3f, 2f)
        val LANGUAGES =
            listOf("en", "de", "es", "fr", "hi", "in", "it", "ko", "pl", "pt", "ru", "zh-rCN")

        fun idle() = shadowOf(Looper.getMainLooper()).idle()

        val PAGES = listOf(
            OnboardingPage(android.R.drawable.ic_menu_camera, "Get Started", "Open the app on both devices."),
            OnboardingPage(
                android.R.drawable.ic_menu_gallery,
                "Paramètres de confidentialité & notifications",
                "Balayez vers le haut pour ouvrir le panneau, réglez le minuteur, changez de mode, " +
                    "puis choisissez les notifications que vous souhaitez recevoir sur votre montre."
            ),
            OnboardingPage(
                android.R.drawable.ic_menu_view,
                "Benachrichtigungen",
                "Lege fest, welche Hinweise auf der Uhr erscheinen."
            ),
            OnboardingPage(android.R.drawable.ic_menu_info_details, "", "")
        )
    }
}
