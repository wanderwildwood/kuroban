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
    fun aTallRowATurnBroughtUnderTopPaddingOpensItsPage() {
        // Whereabouts, 5 Dec 2026: padding 8 above the content, 12 between rows. A turn brings the
        // tall row 5 to the top; the list still lays out row 4 above it, ending in the padding.
        val laidOut = listOf(RowSpan(4, -150, -4), RowSpan(5, 8, 1500))
        val p = PageView(rowsOnPage(laidOut, 8), 700, 9)
        assertEquals(listOf(RowSpan(5, 8, 1500)), p.rows)
        assertNull(p.foot)
        assertEquals(Turn.By(700), forward(p))
        // With no spacing the row above ends right at the padding: still the page before's.
        assertEquals(listOf(RowSpan(5, 8, 1500)), rowsOnPage(listOf(RowSpan(4, -150, 8), RowSpan(5, 8, 1500)), 8))
        // Counted as this page's, it blanked the page and the turn went nowhere.
        val before = PageView(laidOut, 700, 9)
        assertEquals(8, before.foot)
        assertEquals(Turn.To(5), forward(before))
    }

    @Test
    fun rowsShownOnThePageAreKept() {
        // The first page, with padding above row 0, and a page opening part-way into a tall row.
        val first = listOf(RowSpan(0, 8, 200), RowSpan(1, 212, 400))
        assertEquals(first, rowsOnPage(first, 8))
        val within = listOf(RowSpan(2, -1400, 200), RowSpan(3, 212, 900))
        assertEquals(within, rowsOnPage(within, 8))
        // A row that reaches 1 px below the padding is on the page.
        assertEquals(listOf(RowSpan(1, -100, 9)), rowsOnPage(listOf(RowSpan(1, -100, 9)), 8))
        // An empty row at the very top is still the first row: the first page stays the first.
        val empty = listOf(RowSpan(0, 8, 8), RowSpan(1, 8, 300))
        assertEquals(empty, rowsOnPage(empty, 8))
        assertTrue(PageView(rowsOnPage(empty, 8), 700, 2).atStart)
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
     * with PagedColumn's own turnForwardOn and turnBackOn: a row to the top (scrollToItem) or so many
     * pixels (scrollBy), never past the end of the tail, as LazyColumn stops there. Rows are known by
     * [keys] (by their index when they have none). With [remembers] off, every turn back is worked out
     * with nothing to go by, as before 1 Dec 2026.
     */
    private class Sheet(
        val heights: List<Int>,
        val height: Int,
        val tail: Int = height,
        val showsCut: Boolean = true,
        val keys: List<Int> = heights.indices.toList(),
        val trail: PageTrail = PageTrail(),
        var remembers: Boolean = true,
    ) {
        val tops = heights.runningFold(0) { a, h -> a + h }
        var at = 0
        private val end get() = (tops.last() + tail - height).coerceAtLeast(0)

        fun view() = PageView(
            heights.indices.filter { tops[it + 1] > at && tops[it] < at + height }
                .map { RowSpan(it, tops[it] - at, tops[it + 1] - at) },
            height, heights.size, showsCut,
        )

        /** Where the page opens, as LazyListState holds it. */
        fun here(): PageStart = view().rows.first().let { PageStart(it.index, -it.top, keys[it.index]) }

        /** Where scrollToItem(index, offset) puts it. */
        fun toRow(index: Int, offset: Int) { at = (tops[index.coerceAtMost(heights.size - 1)] + offset).coerceIn(0, end) }
        private fun byPixels(px: Int) { at = (at + px).coerceIn(0, end) }

        /** A jump on the bar, or to the end, as PagedColumn makes it. */
        fun jump(index: Int) {
            toRow(index, 0)
            fillLastOn({ view() }, { i, o -> toRow(i, o) }, { byPixels(it) })
        }

        fun turnOn(): Boolean {
            val before = at
            turnForwardOn(trail, { view() }, { here() }, { i, o -> toRow(i, o) }, { byPixels(it) })
            return at != before
        }

        fun turnBack(): Boolean {
            val moves = !view().atStart
            turnBackOn(if (remembers) trail else PageTrail(), { view() }, { here() }, { i, o -> toRow(i, o) }, { byPixels(it) })
            return moves
        }

        /** Today's turn back as it was written before 1 Dec 2026, to hold the one with no memory to. */
        fun turnBackAsBefore(): Boolean {
            val p = view()
            if (p.atStart) return false
            byPixels(-p.height)
            backSnap(view())?.let { toRow(it, 0) }
            return true
        }

        /** Where the page opens: its first row, and how far down into it the page starts (0 = its top). */
        val start: Pair<Int, Int> get() = view().rows.first().let { it.index to -it.top }

        /** Every page from the first, turning forward until the list turns no further. */
        fun startsForward(): List<Pair<Int, Int>> {
            at = 0
            trail.clear()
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
     * of 26 px in runs of whole lines, the short one last (WholeLines cuts it first since 29 Dec 2026;
     * kept so, as a list may still end in a short row under a full page of text).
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
    fun theLastPageIsFilledAndOpensOnARow() {
        // 29 Dec 2026: ten rows of 150 px on a 700 px page. The turn from row 8 brings up the last two;
        // the page opens on row 6, the earliest from which the end still fits.
        val sheet = Sheet(List(10) { 150 }, 700)
        assertEquals(listOf(0 to 0, 4 to 0, 6 to 0), sheet.startsForward())
        assertTrue(sheet.view().atEnd)
        assertEquals(Turn.None, forward(sheet.view()))
        // Back to exactly the pages shown.
        assertEquals(listOf(6 to 0, 4 to 0, 0 to 0), sheet.startsBack())
        // One short row past a full page: all but the first rows again, and it.
        assertEquals(listOf(0 to 0, 1 to 0), Sheet(List(7) { 100 } + 50, 700).startsForward())
        // A row above that is taller than the space left is not opened part-way.
        assertEquals(listOf(0 to 0, 1 to 0, 2 to 0), Sheet(listOf(300, 650, 200), 700).startsForward())
        // Nor is one taller than the page, whose last part the page before showed.
        assertEquals(listOf(0 to 0, 0 to 700, 0 to 800, 1 to 0), Sheet(listOf(1500, 200), 700).startsForward())
    }

    @Test
    fun aJumpToTheEndFillsThePage() {
        for (row in 6..9) {
            val sheet = Sheet(List(10) { 150 }, 700)
            sheet.jump(row)
            assertEquals(6 to 0, sheet.start)
            assertTrue(sheet.view().atEnd)
        }
        // A jump to any other page opens on the row it went to.
        val sheet = Sheet(List(10) { 150 }, 700)
        sheet.jump(5)
        assertEquals(5 to 0, sheet.start)
    }

    @Test
    fun theLastPageOfAnyListIsAsFullAsWholeRowsAllow() {
        val random = kotlin.random.Random(20261229)
        repeat(1000) {
            val heights = unevenRows(random)
            val sheet = Sheet(heights, 700, showsCut = random.nextBoolean())
            val starts = sheet.startsForward()
            val (row, into) = starts.last()
            assertTrue(sheet.view().atEnd)
            // Its last row's last part, or the earliest row from which the rest of the list fits.
            if (into > 0) assertEquals(heights.lastIndex, row)
            else if (row > 0) assertTrue(heights.drop(row - 1).sum() > 700)
            // Every page moves on.
            starts.zipWithNext().forEach { (a, b) -> assertTrue(sheet.tops[a.first] + a.second < sheet.tops[b.first] + b.second) }
        }
    }

    @Test
    fun paddingAboveTheRowsNeverPushesTheLastRowOffTheFilledPage() {
        // Rows stand 40 px down the page's 700; six of 150 px, the last page opened on the last row.
        val pad = 40
        val tops = List(7) { it * 150 }
        var at = 5 * 150
        fun view() = PageView(
            rowsOnPage(tops.dropLast(1).mapIndexed { i, t -> RowSpan(i, t - at + pad, t - at + pad + 150) }.filter { it.bottom > 0 && it.top < 700 }, pad),
            700, 6, true,
        )
        fillLastOn({ view() }, { i, o -> at = tops[i] + o }, { at += it })
        assertEquals(2 * 150, at)
        assertTrue(view().atEnd)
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
        // Just over a page: the second page shows the last row, and above it the row that fits too.
        val two = Sheet(listOf(300, 300, 300), 700)
        assertEquals(listOf(0 to 0, 1 to 0), two.startsForward())
        assertEquals(listOf(1 to 0, 0 to 0), two.startsBack())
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
        // the top of a row, and a turn back with nothing to go by (a page reached by a jump, say)
        // lands on the page it was turned to from or before it (more overlap when the rows above
        // are short), never after it.
        val random = kotlin.random.Random(20261201)
        repeat(300) {
            val heights = List(random.nextInt(1, 40)) { random.nextInt(20, 700) }
            val sheet = Sheet(heights, 700, remembers = false)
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

    /** Rows of uneven heights, some taller than the page, some short. */
    private fun unevenRows(random: kotlin.random.Random): List<Int> = List(random.nextInt(1, 60)) {
        when (random.nextInt(3)) {
            0 -> random.nextInt(20, 300)
            1 -> random.nextInt(20, 700)
            else -> random.nextInt(701, 2500)
        }
    }

    @Test
    fun forwardThenBackReturnsToExactlyThePagesShown() {
        // 1 Dec 2026: any list, the cut row shown or not, rows taller than the page among them.
        val random = kotlin.random.Random(1201)
        var asBeforeDiffered = 0
        repeat(1500) {
            val heights = unevenRows(random)
            for (cut in listOf(true, false)) {
                val sheet = Sheet(heights, 700, showsCut = cut)
                val forth = sheet.startsForward()
                val thumbs = mutableListOf<Thumb>()
                sheet.at = 0
                sheet.trail.clear()
                thumbs += sheet.thumbNow(1000f)
                while (sheet.turnOn()) thumbs += sheet.thumbNow(1000f)
                // The thumb on each page is the one it had going forward.
                val back = mutableListOf(sheet.thumbNow(1000f))
                while (sheet.turnBack()) back += sheet.thumbNow(1000f)
                assertEquals(thumbs.reversed(), back)
                sheet.startsForward()
                assertEquals(forth.reversed(), sheet.startsBack())
                // The turn back as it was, for the record.
                val old = Sheet(heights, 700, showsCut = cut)
                old.toRow(forth.last().first, forth.last().second)
                val starts = mutableListOf(old.start)
                while (old.turnBackAsBefore()) starts += old.start
                if (starts != forth.reversed()) asBeforeDiffered++
            }
        }
        // The old turn back missed on most of these lists; the new one on none.
        assertTrue(asBeforeDiffered > 1000)
    }

    @Test
    fun aRandomWalkTurnsBackToWhereEachTurnForwardCameFrom() {
        val random = kotlin.random.Random(20261202)
        repeat(500) {
            val sheet = Sheet(unevenRows(random), 700, showsCut = random.nextBoolean())
            sheet.at = 0
            val path = mutableListOf(sheet.start)
            repeat(80) {
                if (random.nextInt(3) > 0) {
                    if (sheet.turnOn()) path += sheet.start
                } else if (sheet.turnBack()) {
                    path.removeAt(path.size - 1)
                    assertEquals(path.last(), sheet.start)
                }
            }
        }
    }

    @Test
    fun theLastPartOfATallRowTurnsBackToThePartBeforeIt() {
        val sheet = Sheet(listOf(200, 300, 1600), 700)
        assertEquals(listOf(0 to 0, 2 to 0, 2 to 700, 2 to 900), sheet.startsForward())
        assertEquals(listOf(2 to 900, 2 to 700, 2 to 0, 0 to 0), sheet.startsBack())
        // As it was: a page height back from 900 px into the row opened 200 px into it.
        sheet.toRow(2, 900)
        sheet.turnBackAsBefore()
        assertEquals(2 to 200, sheet.start)
    }

    @Test
    fun withNothingToGoByATurnBackIsTheOneBefore() {
        // An empty trail (a jump, a caller's scrollToItem, restored with none) gives today's turn.
        val random = kotlin.random.Random(31)
        repeat(2000) {
            val heights = List(random.nextInt(1, 40)) { random.nextInt(20, 1500) }
            val sheet = Sheet(heights, 700)
            val old = Sheet(heights, 700)
            sheet.at = random.nextInt(0, sheet.tops.last())
            sheet.toRow(sheet.here().index, 0)
            old.at = sheet.at
            assertEquals(old.turnBackAsBefore(), sheet.turnBack())
            assertEquals(old.at, sheet.at)
        }
    }

    @Test
    fun aJumpLeavesTheTrailAndTheTurnBackIsTheOneBefore() {
        val random = kotlin.random.Random(77)
        repeat(1000) {
            val heights = List(random.nextInt(10, 40)) { random.nextInt(20, 700) }
            val sheet = Sheet(heights, 700)
            repeat(3) { sheet.turnOn() }
            val last = sheet.here()
            sheet.toRow(random.nextInt(heights.size), 0)
            if (sheet.here() == last) return@repeat
            val old = Sheet(heights, 700)
            old.at = sheet.at
            sheet.turnBack()
            old.turnBackAsBefore()
            assertEquals(old.at, sheet.at)
            assertEquals(0, sheet.trail.size)
        }
    }

    @Test
    fun rowsAddedAboveAListWithKeysKeepTheTurnBackExact() {
        // New messages at the top while reading further down: the list keeps its place on its key.
        val random = kotlin.random.Random(5)
        repeat(1000) {
            val n = random.nextInt(5, 50)
            val heights = List(n) { random.nextInt(20, 700) }
            val keys = List(n) { 1000 + it }
            val sheet = Sheet(heights, 700, keys = keys)
            val forth = mutableListOf(sheet.here())
            repeat(random.nextInt(1, 8)) { if (sheet.turnOn()) forth += sheet.here() }
            val here = sheet.here()
            val added = List(random.nextInt(1, 5)) { random.nextInt(20, 700) }
            val grown = Sheet(added + heights, 700, keys = added.indices.map { 5000 + it } + keys, trail = sheet.trail)
            grown.toRow(here.index + added.size, here.offset)
            val back = mutableListOf(grown.here())
            while (back.size < forth.size && grown.turnBack()) back += grown.here()
            assertEquals(forth.reversed().map { it.copy(index = it.index + added.size) }, back)
        }
    }

    @Test
    fun rowsChangedAboveThePageGiveAPageThatTurnsOnToHereOrTheTurnBefore() {
        // Rows with no keys change height above the page (an edit, a picture decoded): the trail is
        // only taken when a turn forward from where it opens lands here, on a row; else the old turn.
        val random = kotlin.random.Random(9)
        var taken = 0
        var refused = 0
        repeat(3000) {
            val n = random.nextInt(3, 40)
            val heights = List(n) { random.nextInt(20, 700) }
            val sheet = Sheet(heights, 700)
            repeat(random.nextInt(1, 10)) { sheet.turnOn() }
            val here = sheet.here()
            val changed = heights.mapIndexed { i, h -> if (i < here.index && random.nextBoolean()) random.nextInt(20, 700) else h }
            val now = Sheet(changed, 700, trail = sheet.trail)
            now.toRow(here.index, here.offset)
            val old = Sheet(changed, 700)
            old.at = now.at
            val had = sheet.trail.size
            now.turnBack()
            old.turnBackAsBefore()
            assertTrue(now.view().rows.first().top >= 0)
            if (had >= 2 && now.trail.size == had - 1) {
                taken++
                val on = forward(now.view()) as Turn.To
                // The last page is filled, so it may open above the row the turn goes to.
                if (sheet.view().atEnd) assertTrue(on.index >= here.index) else assertEquals(here.index, on.index)
            } else {
                refused++
                assertEquals(old.at, now.at)
            }
        }
        assertTrue(taken > 0 && refused > 0)
    }

    @Test
    fun theTrailKeepsOnlyAnUnbrokenRunOfTurns() {
        val trail = PageTrail()
        val a = PageStart(0, 0)
        val b = PageStart(4, 0)
        val c = PageStart(9, 0)
        trail.turnedOn(a, b)
        trail.turnedOn(b, c)
        assertEquals(3, trail.size)
        assertEquals(b, trail.back(c))
        // Not where the last turn left it: nothing to go by.
        assertNull(trail.back(PageStart(10, 0)))
        assertNull(trail.back(PageStart(9, 40)))
        // A turn forward from elsewhere starts it again.
        trail.turnedOn(PageStart(20, 0), PageStart(25, 0))
        assertEquals(2, trail.size)
        assertEquals(PageStart(20, 0), trail.back(PageStart(25, 0)))
        // A turn that did not move leaves it as it is.
        trail.turnedOn(PageStart(25, 0), PageStart(25, 0))
        assertEquals(2, trail.size)
        // A turn back drops the last start.
        trail.turnedBack(PageStart(20, 0))
        assertEquals(1, trail.size)
        assertNull(trail.back(PageStart(20, 0)))
        // At most MOST starts are kept: the oldest go first.
        val long = PageTrail()
        for (i in 0 until 300) long.turnedOn(PageStart(i, 0), PageStart(i + 1, 0))
        assertEquals(PageTrail.MOST, long.size)
        assertEquals(PageStart(299, 0), long.back(PageStart(300, 0)))
        // Rows with keys added above: the starts move with the last one's row; rows taken away
        // above: starts above the top are dropped.
        val keyed = PageTrail()
        keyed.turnedOn(PageStart(0, 0, 100), PageStart(5, 0, 105))
        keyed.turnedOn(PageStart(5, 0, 105), PageStart(9, 0, 109))
        assertEquals(PageStart(8, 0, 105), keyed.back(PageStart(12, 0, 109)))
        assertEquals(PageStart(2, 0, 105), keyed.back(PageStart(6, 0, 109)))
        assertEquals(2, keyed.size)
    }

    @Test
    fun theTrailIsSavedAndRestored() {
        val trail = PageTrail()
        trail.turnedOn(PageStart(0, 0, 7), PageStart(3, 0, 11))
        trail.turnedOn(PageStart(3, 0, 11), PageStart(3, 700, 11))
        val again = PageTrail.restore(trail.save())
        assertEquals(3, again.size)
        assertEquals(PageStart(3, 0, 11), again.back(PageStart(3, 700, 11)))
        // Nothing saved, or a stray number: what can be read is read.
        assertEquals(0, PageTrail.restore(IntArray(0)).size)
        assertEquals(1, PageTrail.restore(intArrayOf(1, 2, 3, 4)).size)
    }

    @Test
    fun theFirstPageLeavesNothingToGoBy() {
        val sheet = Sheet(List(20) { 150 }, 700)
        sheet.startsForward()
        sheet.startsBack()
        assertEquals(0, sheet.trail.size)
    }
}
