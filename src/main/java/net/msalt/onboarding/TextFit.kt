package net.msalt.onboarding

import android.text.Layout
import android.widget.TextView
import kotlin.math.ceil

private val WHITESPACE = Regex("\\s+")

/** 화면에 보이는 글자(대문자 변환 포함)에서 가장 긴 단어의 폭(px)입니다. */
internal fun TextView.longestWordWidth(): Int {
    val shown = transformationMethod?.getTransformation(text, this) ?: text
    return shown.split(WHITESPACE).maxOf { word -> ceil(Layout.getDesiredWidth(word, paint)).toInt() }
}

/** 뷰의 폭이 [width]일 때 모든 단어가 중간에서 끊기지 않고 들어가는지 확인합니다. */
internal fun TextView.fitsWordsIn(width: Int): Boolean =
    longestWordWidth() + compoundPaddingLeft + compoundPaddingRight <= width
