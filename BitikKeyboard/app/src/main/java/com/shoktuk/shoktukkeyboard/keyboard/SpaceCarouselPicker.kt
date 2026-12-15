package com.shoktuk.shoktukkeyboard.keyboard

import Haptics
import android.inputmethodservice.InputMethodService
import android.view.View
import com.shoktuk.shoktukkeyboard.keyboard.BottomRowBuilder.LanguageCarousel
import com.shoktuk.shoktukkeyboard.project.data.WritingSystem

/**
 * The space bar's hold-and-drag keyboard picker (the carousel of keyboards, their layouts above it and the layouts' own
 * choices above that), for a keyboard that is not built from Views: the owner passes the finger's screen position in.
 * It is the same [LanguageCarousel] the old keyboard shows, so the looks and the floors are identical.
 */
class SpaceCarouselPicker(
    private val service: InputMethodService,
    private val textColor: Int,
    private val fill: Int,
    private val systems: () -> List<WritingSystem>,
    private val current: () -> WritingSystem,
    /** The name shown on the space bar follows the card. */
    private val onLabel: (String) -> Unit,
    private val switchTo: (WritingSystem) -> Unit,
    private val reload: () -> Unit
) {
    private var carousel: LanguageCarousel? = null
    var isOpen = false
        private set
    private var startIndex = 0
    private var selected = 0
    private var subIndex = -1
    private var thirdIndex = -1

    fun open(anchor: View, downRawX: Float) {
        val list = systems()
        isOpen = true
        startIndex = list.indexOf(current()).coerceAtLeast(0)
        selected = startIndex
        subIndex = -1
        thirdIndex = -1
        carousel = LanguageCarousel(service, anchor, list, startIndex, textColor, fill, downRawX)
        carousel?.showSub(startIndex, BottomRowBuilder.subOptionsFor(list[startIndex]))
    }

    fun move(anchor: View, rawX: Float, rawY: Float) {
        val active = carousel ?: return
        if (!isOpen) return
        val list = systems()
        val optionsHere = BottomRowBuilder.subOptionsFor(list[selected])
        val floor = when {
            active.subStrip.count > 0 && active.thirdStrip.count > 0 && active.thirdStrip.fingerAtOrAbove(rawY) -> 2
            active.subStrip.count > 0 && active.subStrip.fingerAtOrAbove(rawY) -> 1
            else -> 0
        }
        active.setFloor(floor)
        when (floor) {
            0 -> {
                val index = active.moveTo(active.centerUnder(rawX))
                if (index != selected) {
                    selected = index
                    onLabel(BottomRowBuilder.keyboardLabel(list[index]))
                    Haptics.contextClick(anchor)
                    active.showSub(index, BottomRowBuilder.subOptionsFor(list[index]))
                }
                subIndex = -1
                thirdIndex = -1
            }
            1 -> {
                val sub = active.subStrip.highlight(rawX)
                if (sub != subIndex) {
                    subIndex = sub
                    thirdIndex = -1
                    Haptics.contextClick(anchor)
                    active.thirdStrip.show(active.subStrip.centerOf(sub), optionsHere.getOrNull(sub)?.children.orEmpty())
                }
            }
            else -> {
                val third = active.thirdStrip.highlight(rawX)
                if (third != thirdIndex) {
                    thirdIndex = third
                    Haptics.contextClick(anchor)
                }
            }
        }
    }

    /** The finger lifted ([up]) or the gesture was cancelled: settles the card and switches to what it is on. */
    fun close(up: Boolean) {
        if (!isOpen) return
        val active = carousel
        val target = systems().getOrNull(selected)
        val subChoice = if (up && subIndex >= 0 && target != null) BottomRowBuilder.subOptionsFor(target).getOrNull(subIndex) else null
        val thirdChoice = if (subChoice != null && thirdIndex >= 0) subChoice.children.getOrNull(thirdIndex) else null
        val apply = up && (subChoice != null || (selected != startIndex && target != null))
        isOpen = false
        val finish = {
            carousel?.dismiss()
            carousel = null
            if (subChoice != null && target != null) {
                subChoice.apply()
                thirdChoice?.apply?.invoke()
                if (target != current()) switchTo(target) else reload()
            } else if (apply && target != null) switchTo(target)
        }
        if (active != null) active.snapTo(selected) { finish() } else finish()
        if (!apply) onLabel(BottomRowBuilder.keyboardLabel(current()))
    }
}
