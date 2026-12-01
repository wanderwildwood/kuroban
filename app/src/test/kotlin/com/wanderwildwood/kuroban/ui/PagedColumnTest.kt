package com.wanderwildwood.kuroban.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PagedColumnTest {
    private fun page(height: Int, count: Int, vararg rows: Triple<Int, Int, Int>) =
        PageView(rows.map { RowSpan(it.first, it.second, it.third) }, height, count)

    /** The same page in a list of tall rows that shows the row cut at the foot. */
    private fun cutPage(height: Int, count: Int, vararg rows: Triple<Int, Int, Int>) =
        PageView(rows.map { RowSpan(it.first, it.second, it.third) }, height, count, showsCut = true)

    @Test
    fun aRowCutAtTheFootOpensTheNextPageAndIsNotDrawn() {
        // Today as it was cut: the strip, the air, the sun, and the credits running off the foot.
        val p = page(700, 8, Triple(4, 0, 220), Triple(5, 220, 360), Triple(6, 360, 520), Triple(7, 520, 760))
        assertEquals(Turn.To(7), forward(p))
        assertEquals(520, p.foot)
        assertFalse(p.atEnd)
        assertTrue(p.pages)
    }

    @Test
    fun theLastPageStartsOnItsRowAndTurnsNoFurther() {
        val p = page(700, 8, Triple(7, 0, 240))
        assertEquals(Turn.None, forward(p))
        assertNull(p.foot)
        assertTrue(p.atEnd)
    }

    @Test
    fun aPageThatFitsExactlyTurnsToTheRowAfterIt() {
        val p = page(400, 10, Triple(0, 0, 100), Triple(1, 100, 200), Triple(2, 200, 300), Triple(3, 300, 400))
        assertEquals(Turn.To(4), forward(p))
        assertNull(p.foot)
    }

    @Test
    fun aListThatFitsDoesNotPage() {
        val p = page(700, 3, Triple(0, 0, 100), Triple(1, 100, 200), Triple(2, 200, 300))
        assertFalse(p.pages)
        assertEquals(Turn.None, forward(p))
        assertTrue(p.atStart)
    }

    @Test
    fun aRowTallerThanThePageIsReadAPageAtATime() {
        val p = page(700, 3, Triple(1, 0, 1600))
        assertEquals(Turn.By(700), forward(p))
        assertNull(p.foot)
        val near = page(700, 3, Triple(1, -1400, 200), Triple(2, 200, 900))
        assertEquals(Turn.To(2), forward(near))
    }

    @Test
    fun aTallFirstRowBelowTopPaddingIsStillReadAPageAtATime() {
        // Padding above the list puts the first row's top at 36, not 0.
        assertEquals(Turn.By(700), forward(page(700, 2, Triple(0, 36, 1636))))
        // A short row above a tall one: the tall one is cut, not first, so the page turns to it.
        assertEquals(Turn.To(1), forward(page(700, 3, Triple(0, 36, 200), Triple(1, 200, 1900))))
    }

    @Test
    fun aTurnBackLandsOnARow() {
        assertEquals(3, backSnap(page(700, 9, Triple(2, -60, 120), Triple(3, 120, 300))))
        assertNull(backSnap(page(700, 9, Triple(0, 0, 120), Triple(1, 120, 300))))
        assertNull(backSnap(page(700, 9, Triple(2, -900, 100), Triple(3, 100, 300))))
    }

    @Test
    fun theDefaultPaintsOutTheCutRow() {
        val p = page(700, 20, Triple(0, 0, 240), Triple(1, 240, 480), Triple(2, 480, 720))
        assertFalse(p.showsCut)
        assertEquals(480, p.foot)
    }

    @Test
    fun aCutRowShownAtTheFootIsDrawnAndOpensTheNextPage() {
        // An inbox: three messages whole, the fourth cut through by the foot.
        val p = cutPage(700, 20, Triple(0, 0, 200), Triple(1, 200, 400), Triple(2, 400, 600), Triple(3, 600, 800))
        assertNull(p.foot)
        assertEquals(Turn.To(3), forward(p))
        assertFalse(p.atEnd)
        assertTrue(p.pages)
        assertEquals(listOf(0, 1, 2), p.whole.map { it.index })
    }

    @Test
    fun aCutRowShownTurnsAPageOnAndSkipsNothing() {
        // Each turn opens on the row the last page cut, so every row is whole on some page.
        val heights = listOf(180, 260, 200, 150, 300, 220, 240, 190)
        val tops = heights.runningFold(0) { a, h -> a + h }
        val height = 700
        var start = 0
        val seenWhole = mutableSetOf<Int>()
        repeat(heights.size) {
            if (start >= heights.size) return@repeat
            val rows = (start until heights.size).map { RowSpan(it, tops[it] - tops[start], tops[it + 1] - tops[start]) }
                .filter { it.top < height }
            val p = PageView(rows, height, heights.size, showsCut = true)
            seenWhole += p.whole.map { it.index }
            start = when (val t = forward(p)) {
                is Turn.To -> t.index.also { assertTrue(it > start) }
                else -> heights.size
            }
        }
        assertEquals((heights.indices).toSet(), seenWhole)
    }

    @Test
    fun theLastPageWithTheCutRowShownOpensOnARowAndTurnsNoFurther() {
        // 1 Dec 2026: the blank tail lets the last page open on a row, with blank space under the end.
        val p = cutPage(700, 8, Triple(5, 0, 240), Triple(6, 240, 460), Triple(7, 460, 580))
        assertNull(p.foot)
        assertTrue(p.atEnd)
        assertEquals(Turn.None, forward(p))
        // A turn back from it still lands on a row.
        assertEquals(3, backSnap(cutPage(700, 8, Triple(2, -80, 100), Triple(3, 100, 400), Triple(4, 400, 760))))
    }

    @Test
    fun aRowTallerThanThePageIsStillReadAPageAtATimeWithTheCutRowShown() {
        val p = cutPage(700, 3, Triple(1, 0, 1600))
        assertEquals(Turn.By(700), forward(p))
        assertNull(p.foot)
    }

    @Test
    fun aListThatGotShorterUnderThePageIsStranded() {
        // Level's Settings: on the page that opened with "Forget calibration", which then went.
        // Only the blank tail is left (no rows), or the row is still there with no height.
        assertTrue(stranded(page(700, 8)))
        assertTrue(stranded(page(700, 8, Triple(7, 0, 0))))
        // Not the first page, nor a page that still shows a row, nor an empty list.
        assertFalse(stranded(page(700, 8, Triple(7, 0, 240))))
        assertFalse(stranded(page(700, 8, Triple(6, -40, 0), Triple(7, 0, 120))))
        assertFalse(stranded(page(700, 8, Triple(0, 0, 0), Triple(1, 0, 0))))
        assertFalse(stranded(page(700, 0)))
        // With the cut row shown the list has the tail too (1 Dec 2026): rows gone from under the
        // last page leave it on the tail alone, and it comes back the same way.
        assertTrue(stranded(cutPage(700, 8)))
        assertFalse(stranded(cutPage(700, 8, Triple(7, 0, 120))))
        assertFalse(stranded(cutPage(700, 0)))
    }

    @Test
    fun theLastRealPageIsNotStrandedAndTurnsNoFurther() {
        // Where the list comes back to: the last row on the foot, a whole row at the top.
        val p = page(700, 8, Triple(4, 0, 160), Triple(5, 160, 400), Triple(6, 400, 420), Triple(7, 420, 700))
        assertFalse(stranded(p))
        assertTrue(p.atEnd)
        assertEquals(Turn.None, forward(p))
        assertTrue(p.pages)
    }

    @Test
    fun aListThatGrowsUnderItsBarIsLaidOutAgainWithoutIt() {
        // Wallet's Settings: the keyboard closes and the page is taller again.
        assertTrue(recheckBar(barShown = true, wasWidth = 440, wasHeight = 380, width = 440, height = 640))
        // Turned sideways, wider.
        assertTrue(recheckBar(barShown = true, wasWidth = 440, wasHeight = 640, width = 760, height = 360))
        // No bar: nothing to take back.
        assertFalse(recheckBar(barShown = false, wasWidth = 440, wasHeight = 380, width = 480, height = 640))
        // Shrinking (the keyboard coming up, or the bar arriving) leaves the bar as it is decided.
        assertFalse(recheckBar(barShown = true, wasWidth = 480, wasHeight = 640, width = 440, height = 640))
        assertFalse(recheckBar(barShown = true, wasWidth = 440, wasHeight = 640, width = 440, height = 380))
        // The same size again, and the first layout of all (no size before it).
        assertFalse(recheckBar(barShown = true, wasWidth = 440, wasHeight = 640, width = 440, height = 640))
        assertFalse(recheckBar(barShown = true, wasWidth = 0, wasHeight = 0, width = 440, height = 640))
    }

    @Test
    fun aTapOnTheBarJumpsToTheRowUnderIt() {
        // 100 rows, 10 whole on a page, a bar 1000 px tall: the slider is 100 px, its middle comes to the tap.
        assertEquals(0, jumpTarget(50f, 1000, 10, 100))
        assertEquals(45, jumpTarget(500f, 1000, 10, 100))
        assertEquals(95, jumpTarget(1000f, 1000, 10, 100))
        // Above the top and past the foot stay on the list.
        assertEquals(0, jumpTarget(-20f, 1000, 10, 100))
        assertEquals(99, jumpTarget(1400f, 1000, 10, 100))
        // No rows, or no bar yet: nowhere to go.
        assertNull(jumpTarget(500f, 1000, 1, 0))
        assertNull(jumpTarget(500f, 0, 10, 100))
    }

    @Test
    fun aTapAfterATurnUsesThePageAsItIsNow() {
        // The same tap with the same count lands elsewhere once fewer rows are whole on the page:
        // the handler is given the page as it is at the tap, not as it was when the bar was drawn.
        val before = jumpTarget(500f, 1000, 10, 100)
        val after = jumpTarget(500f, 1000, 2, 100)
        assertEquals(45, before)
        assertEquals(49, after)
    }

    @Test
    fun aRowTallerThanThePageGetsAThumbMeasuredInPixels() {
        // One 3000 px row on a 600 px page, bar 1000 px: the thumb is a fifth of the bar.
        fun at(top: Int) = thumb(1000f, page(600, 1, Triple(0, top, top + 3000)), 1, 0)
        val start = at(0)
        assertEquals(200f, start.height, 0.01f)
        assertEquals(0f, start.offset, 0.01f)
        assertTrue(start.filled)
        // Scrolled to the middle of its 2400 px of travel, and to the end.
        assertEquals(400f, at(-1200).offset, 0.01f)
        assertEquals(800f, at(-2400).offset, 0.01f)
        // Past the end it stays on the bar.
        assertEquals(800f, at(-2600).offset, 0.01f)
    }

    @Test
    fun aListOfSeveralRowsKeepsItsRowCountThumb() {
        val p = page(700, 20, Triple(5, 0, 350), Triple(6, 350, 700))
        val t = thumb(1000f, p, 2, 5)
        assertEquals(100f, t.height, 0.01f)
        assertEquals(5f / 18f * 900f, t.offset, 0.01f)
        assertTrue(t.filled)
        // Everything on one page: nothing drawn.
        assertFalse(thumb(1000f, page(700, 2, Triple(0, 0, 300), Triple(1, 300, 600)), 2, 0).filled)
        // One short row is not a tall row.
        assertFalse(thumb(1000f, page(700, 1, Triple(0, 0, 300)), 1, 0).filled)
    }

    /**
     * A list as LazyColumn lays it out, to walk its pages here: rows of [heights] one under another,
     * then the blank [tail] (PagedColumn's is the page's height), on a page [height] tall. It turns
     * as PagedColumn's turnForward and turnBack do: a row to the top (scrollToItem) or so many pixels
     * (scrollBy), never past the end of the tail, as LazyColumn stops there.
     */
    private class Sheet(val heights: List<Int>, val height: Int, val tail: Int = height) {
        val tops = heights.runningFold(0) { a, h -> a + h }
        var at = 0
        private val end get() = (tops.last() + tail - height).coerceAtLeast(0)

        fun view() = PageView(
            heights.indices.filter { tops[it + 1] > at && tops[it] < at + height }
                .map { RowSpan(it, tops[it] - at, tops[it + 1] - at) },
            height, heights.size, showsCut = true,
        )

        private fun toItem(index: Int) { at = tops[index].coerceAtMost(end) }
        private fun by(px: Int) { at = (at + px).coerceIn(0, end) }

        fun turnOn(): Boolean = when (val t = forward(view())) {
            is Turn.To -> { toItem(t.index); true }
            is Turn.By -> { by(t.px); true }
            Turn.None -> false
        }

        fun turnBack(): Boolean {
            val p = view()
            if (p.atStart) return false
            by(-p.height)
            backSnap(view())?.let { toItem(it) }
            return true
        }

        /** Where the page opens: its first row, and how far down into it the page starts (0 = its top). */
        val start: Pair<Int, Int> get() = view().rows.first().let { it.index to -it.top }

        /** Every page from the first, turning forward until the list turns no further. */
        fun startsForward(): List<Pair<Int, Int>> {
            at = 0
            val starts = mutableListOf(start)
            while (turnOn()) starts += start
            return starts
        }

        /** From where it is, every page turning back until the first. */
        fun startsBack(): List<Pair<Int, Int>> {
            val starts = mutableListOf(start)
            while (turnBack()) starts += start
            return starts
        }

        /** The scrollbar's thumb on this page, worked out as PageBar does. */
        fun thumbNow(barHeight: Float): Thumb {
            val p = view()
            val whole = p.whole
            return thumb(barHeight, p, whole.size.coerceAtLeast(1), whole.firstOrNull()?.index ?: p.rows.first().index)
        }
    }

    /**
     * A note's long paragraph at the end of a list, on a 690 px page: three short rows, then 64 lines
     * of 26 px cut into runs of whole lines (WholeLines: 26, 26 and 12 lines).
     */
    private val textAtTheEnd = listOf(120, 80, 80, 26 * 26, 26 * 26, 12 * 26)
    private val textPage = 690

    @Test
    fun aLongTextRowSpanningTheEndOpensTheLastPageOnAWholeLine() {
        val sheet = Sheet(textAtTheEnd, textPage)
        // Every page opens at the top of a row, the last one included: the run the page before cut.
        assertEquals(listOf(0 to 0, 3 to 0, 4 to 0, 5 to 0), sheet.startsForward())
        assertTrue(sheet.view().atEnd)
        // As it was (7 Nov, no tail): the list stopped flush with the foot, so the last page opened
        // 298 px down the run before the last, 12 px into its twelfth line: that line cut in half.
        val flush = Sheet(textAtTheEnd, textPage, tail = 0)
        assertEquals(4 to 298, flush.startsForward().last())
        assertEquals(12, 298 % 26)
    }

    @Test
    fun aListEndingExactlyOnALineHasNoBlankPageAfterIt() {
        // Fourteen rows of 100 px on a 700 px page: two full pages, and the second turns no further.
        val sheet = Sheet(List(14) { 100 }, 700)
        assertEquals(listOf(0 to 0, 7 to 0), sheet.startsForward())
        assertEquals(Turn.None, forward(sheet.view()))
        assertEquals(listOf(7 to 0, 0 to 0), sheet.startsBack())
        // The same with text: 27 lines of 26 px fill a 702 px page to the pixel.
        val text = Sheet(listOf(27 * 26, 27 * 26), 702)
        assertEquals(listOf(0 to 0, 1 to 0), text.startsForward())
        assertTrue(text.view().atEnd)
    }

    @Test
    fun aLastRowTallerThanThePageIsReadToItsEnd() {
        val sheet = Sheet(listOf(200, 300, 1600), 700)
        // It opens a page at its top, is read a page at a time, and the last of it ends the list.
        assertEquals(listOf(0 to 0, 2 to 0, 2 to 700, 2 to 900), sheet.startsForward())
        assertTrue(sheet.view().atEnd)
        assertNull(sheet.view().foot)
        // On its last page the thumb is at the foot of the bar.
        val t = sheet.thumbNow(1000f)
        assertEquals(1000f - t.height, t.offset, 0.01f)
    }

    @Test
    fun shortListsOpenOnTheirFirstRowAndTurnNoFurther() {
        val one = Sheet(listOf(100, 200, 150), 700)
        assertEquals(listOf(0 to 0), one.startsForward())
        assertFalse(one.view().pages)
        assertTrue(one.view().atStart)
        assertFalse(one.turnBack())
        assertFalse(stranded(one.view()))
        // Just over a page: the last row opens the second page, with blank space under it.
        val two = Sheet(listOf(300, 300, 300), 700)
        assertEquals(listOf(0 to 0, 2 to 0), two.startsForward())
        assertEquals(listOf(2 to 0, 0 to 0), two.startsBack())
        // No rows at all: nothing to turn, and not stranded.
        val none = PageView(emptyList(), 700, 0, showsCut = true)
        assertEquals(Turn.None, forward(none))
        assertFalse(stranded(none))
    }

    @Test
    fun turningForwardThenBackLandsOnTheSameStarts() {
        for (heights in listOf(textAtTheEnd, List(20) { 150 }, listOf(180, 260, 200, 150, 300, 220, 240, 190))) {
            val sheet = Sheet(heights, if (heights === textAtTheEnd) textPage else 700)
            val forth = sheet.startsForward()
            assertEquals(forth.reversed(), sheet.startsBack())
        }
    }

    @Test
    fun anyListIsReadWholeAndATurnBackNeverOpensOnHalfARow() {
        // Rows of any height up to a page: every row is whole on some page, every page opens at
        // the top of a row, and a turn back from a page lands on the page it was turned to from
        // or before it (more overlap when the rows above are short), never after it.
        val random = kotlin.random.Random(20261201)
        repeat(300) {
            val heights = List(random.nextInt(1, 40)) { random.nextInt(20, 700) }
            val sheet = Sheet(heights, 700)
            sheet.at = 0
            val seen = mutableSetOf<Int>()
            var from = sheet.start
            seen += sheet.view().whole.map { it.index }
            while (sheet.turnOn()) {
                val to = sheet.start
                assertEquals(0, to.second)
                seen += sheet.view().whole.map { it.index }
                sheet.turnBack()
                assertEquals(0, sheet.start.second)
                assertTrue(sheet.start.first <= from.first)
                // Back to the page turned to, to go on.
                sheet.at = sheet.tops[to.first]
                from = to
            }
            assertTrue(sheet.view().atEnd)
            assertEquals(heights.indices.toSet(), seen)
        }
    }

    @Test
    fun theThumbIsAtTheFootOfTheBarOnTheLastPage() {
        val sheet = Sheet(List(20) { 150 }, 700)
        val starts = sheet.startsForward()
        assertEquals(16 to 0, starts.last())
        val last = sheet.thumbNow(1000f)
        assertEquals(1000f - last.height, last.offset, 0.01f)
        assertTrue(last.filled)
        // Not before it.
        sheet.turnBack()
        val before = sheet.thumbNow(1000f)
        assertTrue(before.offset < 1000f - before.height)
        // The long text's last page too.
        val text = Sheet(textAtTheEnd, textPage)
        text.startsForward()
        val t = text.thumbNow(1000f)
        assertEquals(1000f - t.height, t.offset, 0.01f)
    }
}
