package com.wanderwildwood.kuroban.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HouseAboutTest {
    private val data = AboutData(
        title = "Sample 0.1.0",
        sections = listOf(
            AboutSection(null, "Counts the days."),
            AboutSection("Privacy", "Nothing leaves the phone."),
            AboutSection(null, "No ads."),
            AboutSection("How to contact us", "Write to email@wanderthe.dev."),
            AboutSection("Terms", "GPL-3.0-only."),
        ),
        sourceUrl = "https://github.com/wanderwildwood/sample",
        links = listOf(AboutLinkData("example.org/work", "https://example.org/work")),
    )

    private val licences = LicencesData(
        appName = "Sample",
        sourceUrl = "https://github.com/wanderwildwood/sample",
        licenceLine = "Sample is free software: GPL-3.0-only.",
        components = listOf(LicenceComponent("Okio", "Square", "Apache-2.0", "https://square.github.io/okio/")),
        texts = listOf(LicenceText("gpl", "GPL (full text)", 0, "GPL one.\n\nGPL two."), LicenceText("apache", "Apache (full text)", 0, "Apache one.")),
    )

    private fun drawers(rows: List<AboutRow>) = rows.filterIsInstance<AboutRow.Drawer>().map { it.drawer }

    @Test fun rowsAreInStyleOrder() {
        val rows = aboutRows(data)
        assertEquals(AboutRow.Intro(0, "Counts the days."), rows[0])
        assertEquals(AboutRow.Link("github.com/wanderwildwood/sample", "https://github.com/wanderwildwood/sample"), rows[1])
        assertEquals(AboutRow.Llama, rows[2])
        assertEquals(listOf("Privacy", "How to contact us", "Terms"), drawers(rows.subList(3, 6)).map { it.heading })
        assertEquals(AboutRow.Licences, rows[6])
        assertEquals("Links", (rows[7] as AboutRow.Drawer).drawer.heading)
        assertEquals(8, rows.size)
    }

    @Test fun theShortDescriptionIsPlainTextNotADrawer() {
        val two = data.copy(sections = listOf(AboutSection(null, "Counts the days."), AboutSection(null, "Offline.")) + data.sections.drop(1))
        assertEquals(listOf("Counts the days.", "Offline."), aboutIntro(two))
        val d = aboutDrawers(two)
        assertTrue(d.none { it.heading == "What it does" })
        assertTrue(d.flatMap { it.bodies }.none { it == "Counts the days." || it == "Offline." })
        val items = aboutItems(aboutRows(two), d.map { it.key }.toSet(), "Licenses") { emptyList() }
        val intro = items.take(2)
        assertEquals(listOf("intro.0", "intro.1"), intro.map { it.key })
        assertEquals(listOf("Counts the days.", "Offline."), intro.map { (it as AboutItem.Text).text })
        // the same keys whatever is open
        assertEquals(intro, aboutItems(aboutRows(two), emptySet(), "Licenses") { error("closed") }.take(2))
    }

    @Test fun headedWordsStayInTheirDrawers() {
        val d = aboutDrawers(data)
        assertEquals(listOf("Nothing leaves the phone.", "No ads."), d[0].bodies)
        assertEquals(data.sections.drop(1).map { it.body }, d.flatMap { it.bodies })
    }

    @Test fun contactGoesWhereTheAddressIs() {
        val d = aboutDrawers(data)
        assertEquals(ABOUT_CONTACT_EMAIL, d.single { it.heading == "How to contact us" }.contact)
        assertEquals(1, d.count { it.contact != null })
        val bare = aboutDrawers(data.copy(sections = listOf(AboutSection("Terms", "GPL-3.0-only.")), links = emptyList()))
        assertEquals(listOf("Terms", "Contact"), bare.map { it.heading })
        assertEquals(ABOUT_CONTACT_EMAIL, bare.last().contact)
    }

    @Test fun theAddressParagraphIsTheContactRow() {
        val items = aboutItems(aboutRows(data), setOf("d1"), "Licenses") { emptyList() }
        val contact = items.filterIsInstance<AboutItem.Contact>().single()
        assertEquals("d1.contact", contact.key)
        assertEquals(ABOUT_CONTACT_EMAIL, contact.address)
        assertEquals("Write to email@wanderthe.dev.", contact.label)
        assertTrue(items.filterIsInstance<AboutItem.Text>().none { ABOUT_CONTACT_EMAIL in it.text })
        // a paragraph before the address one stays text, in its place
        val two = data.copy(sections = listOf(AboutSection("How to contact us", "We read everything."), AboutSection(null, "Write to email@wanderthe.dev.")))
        val rows = aboutItems(aboutRows(two), setOf("d0"), "Licenses") { emptyList() }.dropWhile { it.key != "d0" }
        assertEquals(listOf("d0", "d0.0", "d0.contact"), rows.take(3).map { it.key })
        assertEquals("Write to email@wanderthe.dev.", (rows[2] as AboutItem.Contact).label)
    }

    @Test fun withNoAddressParagraphTheWriteToRowStays() {
        val none = data.copy(sections = listOf(AboutSection("How to contact us", "Use the forum.")), links = emptyList())
        val items = aboutItems(aboutRows(none), setOf("d0", "contact"), "Licenses") { emptyList() }
        assertEquals(listOf("d0", "d0.0", ABOUT_LICENCES_KEY, "contact", "contact.contact"), items.dropWhile { it.key != "d0" }.map { it.key })
        assertNull((items.last() as AboutItem.Contact).label)
    }

    @Test fun drawerNamesComeFromTheLabels() {
        val labels = AboutLabels("Close", "Licenses", "Feed", { it }, { it }, { it }, intro = "In short", contact = "Write", links = "Pages")
        val names = drawers(aboutRows(data.copy(sections = listOf(AboutSection(null, "x"))), labels)).map { it.heading }
        assertEquals(listOf("Pages", "Write"), names)
    }

    @Test fun allClosedShowsTheTopPlainThenHeads() {
        val items = aboutItems(aboutRows(data), emptySet(), "Licenses") { error("closed") }
        assertEquals(8, items.size)
        assertEquals(AboutItem.Text("intro.0", "Counts the days."), items[0])
        assertTrue(items[1] is AboutItem.Link && items[2] == AboutItem.Llama)
        assertTrue(items.drop(3).all { it is AboutItem.Head && !it.open })
    }

    @Test fun anOpenDrawerShowsItsRowsOneByOne() {
        val rows = aboutRows(data)
        val items = aboutItems(rows, setOf("d0", "d1", "d2", "links"), "Licenses") { emptyList() }
        val keys = items.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(listOf("d0.0", "d0.1"), keys.filter { it.startsWith("d0.") })
        assertTrue(items.any { it is AboutItem.Contact && it.key == "d1.contact" })
        assertTrue(items.any { it is AboutItem.Link && it.url == "https://example.org/work" })
    }

    @Test fun licensesOpenInline() {
        var read = 0
        val closed = aboutLicenceItems(licences, emptySet(), { read++; it.content!! }, { "$it needs none" })
        assertEquals(0, read)
        assertEquals(listOf("lic.line", "lic/app", "lic/lib:Okio"), closed.map { it.key })
        val lib = aboutLicenceItems(licences, setOf("lic/lib:Okio"), { read++; it.content!! }, { "$it needs none" })
        assertEquals(1, read)
        assertEquals(listOf("Apache-2.0", "Apache (full text)", "Apache one."), lib.filterIsInstance<AboutItem.Text>().drop(1).map { it.text })
        assertTrue(lib.any { it is AboutItem.Link && it.url == "https://square.github.io/okio/" })
        val app = aboutLicenceItems(licences, setOf("lic/app"), { it.content!! }, { it })
        assertEquals(listOf("GPL one.", "GPL two."), app.filterIsInstance<AboutItem.Text>().filter { it.key.startsWith("lic/app.t0.") }.map { it.text })
        val items = aboutItems(aboutRows(data), setOf(ABOUT_LICENCES_KEY), "Licenses") { closed }
        assertEquals(closed, items.subList(7, 7 + closed.size))
    }

    private fun licencePages(open: Set<String>) = aboutLicenceItems(licences, open, { it.content!! }, { "$it needs none" })

    @Test fun aHeadingOpensAPageOfItsOwnRows() {
        val rows = aboutRows(data)
        val privacy = aboutPage(rows, "d0", "Licenses", ::licencePages)!!
        assertEquals("Privacy", privacy.heading)
        assertNull(privacy.subtitle)
        assertEquals(listOf(AboutItem.Text("d0.0", "Nothing leaves the phone."), AboutItem.Text("d0.1", "No ads.")), privacy.items)
        // the address sentence is still the contact row, on its page
        val contact = aboutPage(rows, "d1", "Licenses", ::licencePages)!!
        assertEquals("How to contact us", contact.heading)
        assertEquals("Write to email@wanderthe.dev.", (contact.items.single() as AboutItem.Contact).label)
        val links = aboutPage(rows, "links", "Licenses", ::licencePages)!!
        assertEquals("https://example.org/work", (links.items.single() as AboutItem.Link).url)
        // every heading row of the dialog has a page, and no page holds another section's words
        val heads = aboutItems(rows, emptySet(), "Licenses") { error("closed") }.filterIsInstance<AboutItem.Head>()
        assertEquals(listOf("d0", "d1", "d2", ABOUT_LICENCES_KEY, "links"), heads.map { it.key })
        heads.forEach { h -> assertEquals(h.heading, aboutPage(rows, h.key, "Licenses", ::licencePages)!!.heading) }
        assertEquals(listOf("GPL-3.0-only."), aboutPage(rows, "d2", "Licenses", ::licencePages)!!.items.map { (it as AboutItem.Text).text })
        assertNull(aboutPage(rows, "d9", "Licenses", ::licencePages))
        assertNull(aboutPage(rows, "source", "Licenses", ::licencePages))
    }

    @Test fun licensesIsAPageAndEachLibraryAPageUnderIt() {
        val rows = aboutRows(data)
        val list = aboutPage(rows, ABOUT_LICENCES_KEY, "Licenses", ::licencePages)!!
        assertEquals("Licenses", list.heading)
        assertEquals(listOf("lic.line", "lic/app", "lic/lib:Okio"), list.items.map { it.key })
        assertTrue(list.items.drop(1).all { it is AboutItem.Head })
        val lib = aboutPage(rows, "lic/lib:Okio", "Licenses", ::licencePages)!!
        assertEquals("Okio", lib.heading)
        assertEquals("Square", lib.subtitle)
        assertEquals(listOf("Apache-2.0", "Apache (full text)", "Apache one."), lib.items.filterIsInstance<AboutItem.Text>().map { it.text })
        assertTrue(lib.items.any { it is AboutItem.Link && it.url == "https://square.github.io/okio/" })
        assertTrue(lib.items.none { it is AboutItem.Head })
        val app = aboutPage(rows, "lic/app", "Licenses", ::licencePages)!!
        assertEquals(listOf("GPL one.", "GPL two."), app.items.filter { it.key.startsWith("lic/app.t0.") }.map { (it as AboutItem.Text).text })
        assertNull(aboutPage(rows, "lic/lib:Nothing", "Licenses", ::licencePages))
        // Close or Back: a library to Licenses, any other page to the dialog
        assertEquals(ABOUT_LICENCES_KEY, aboutPageParent("lic/lib:Okio"))
        assertNull(aboutPageParent(ABOUT_LICENCES_KEY))
        assertNull(aboutPageParent("d0"))
    }

    @Test fun aLongTextIsARowPerParagraph() {
        val long = data.copy(sections = listOf(AboutSection("Privacy", "One.\n\nTwo, still two.\n \nThree."), AboutSection(null, "Four.")))
        val page = aboutPage(aboutRows(long), "d0", "Licenses", ::licencePages)!!
        assertEquals(listOf("One.", "Two, still two.", "Three.", "Four."), page.items.map { (it as AboutItem.Text).text })
        assertEquals(listOf("d0.0/0", "d0.0/1", "d0.0/2", "d0.1"), page.items.map { it.key })
        // links and the contact row are left as they are
        val contact = AboutItem.Contact("c", ABOUT_CONTACT_EMAIL, label = "Write.\n\nNow.")
        assertEquals(listOf(contact), aboutParagraphs(listOf(contact)))
    }

    @Test fun readingTextIsEighteenOnATallerLine() {
        assertTrue(ABOUT_BODY_SP >= 18f)
        assertTrue(ABOUT_BODY_LINE_SP >= ABOUT_BODY_SP * 1.4f)
    }

    @Test fun drawerLabelsDefaultToEnglish() {
        val labels = AboutLabels("Close", "Licenses", "Feed the llamas", { it }, { it }, { it })
        assertEquals("Open Privacy", labels.openDrawer("Privacy"))
        assertEquals("Close Privacy", labels.closeDrawer("Privacy"))
        assertNull(aboutDrawers(data).first().contact)
    }

    @Test fun mailUriCarriesTheSubject() {
        assertEquals("mailto:email@wanderthe.dev?subject=Cycle%200.3.6", aboutMailUri(ABOUT_CONTACT_EMAIL, "Cycle 0.3.6"))
        assertEquals("mailto:a@example.org?subject=Dream%20Log%20%26%20more", aboutMailUri("a@example.org", "Dream Log & more"))
    }

    @Test fun addressDropsSchemeAndSlash() {
        assertEquals("wanderthe.dev", aboutAddress("https://wanderthe.dev"))
        assertEquals("square.link/u/AGu8oT10", aboutAddress(ABOUT_DONATE_URL))
        assertEquals("example.org/a", aboutAddress("https://example.org/a/"))
    }

    @Test fun goodDataHasNoProblems() = assertEquals(emptyList<String>(), aboutProblems(data))

    @Test fun problemsAreFound() {
        val bad = data.copy(
            title = " ",
            sections = listOf(AboutSection("Empty", "")),
            sourceUrl = "http://example.org/x",
            links = listOf(AboutLinkData("a", "http://a"), AboutLinkData("a", "https://a")),
        )
        val problems = aboutProblems(bad)
        assertEquals(5, problems.size)
        assertTrue(problems.any { it.contains("title") })
        assertTrue(problems.any { it.contains("not https") })
        assertTrue(problems.any { it.contains("twice") })
    }

    // 22 Nov 2026: a paragraph taller than the page is cut into runs of whole lines.
    private fun bottoms(lines: Int, height: Float = 26f) = (1..lines).map { it * height }

    @Test
    fun lineGroupsFillEachPageWithWholeLines() {
        // 30 lines of 26 px on a 300 px page with a 12 px gap above each run:
        // each run has 288 px (11 lines), then the rest.
        val groups = aboutLineGroups(bottoms(30), gap = 12f, room = 300f)
        assertEquals(listOf(0..10, 11..21, 22..29), groups)
        // Every line in exactly one run, in order.
        assertEquals((0..29).toList(), groups.flatMap { it.toList() })
    }

    @Test
    fun lineGroupsNeverLeaveARunTallerThanThePage() {
        val b = bottoms(47, 34.5f)
        val groups = aboutLineGroups(b, gap = 12f, room = 590f)
        groups.forEachIndexed { i, g ->
            val top = if (g.first == 0) 0f else b[g.first - 1]
            assertTrue("run $i is ${b[g.last] - top} px", b[g.last] - top + 12f <= 590f)
        }
    }

    @Test
    fun aLineTallerThanThePageStillGetsARun() {
        assertEquals(listOf(0..0, 1..1), aboutLineGroups(listOf(400f, 800f), gap = 12f, room = 300f))
    }

    @Test
    fun aParagraphThatFitsIsOneRun() {
        assertEquals(listOf(0..4), aboutLineGroups(bottoms(5), gap = 12f, room = 300f))
    }

    // 29 Dec 2026: a paragraph that does not fit fills its page and goes on at the top of the next.
    // Every "line" here is one word of the text, 26 px tall.
    private fun words(from: Int, count: Int) = (from until from + count).joinToString(" ") { "w%02d".format(it) }
    private fun cut(items: List<AboutItem>, used: Float? = 0f) = aboutCutPage(
        items, room = 300f, gap = 12f, used = used,
        lay = { _, t ->
            val n = t.split(" ").size
            AboutLaid(n * 26f, bottoms(n), List(n) { minOf((it + 1) * 4, t.length) })
        },
        other = { if (it is AboutItem.Link) 54f else null },
    )
    private fun texts(items: List<AboutItem>) = items.filterIsInstance<AboutItem.Text>().map { it.text }

    @Test
    fun aParagraphFillsItsPageAndGoesOnAtTheTopOfTheNext() {
        // 5 lines and the gap are 142 px; 158 are left, 146 under the next gap: 5 lines of the 8.
        val out = cut(listOf(AboutItem.Text("a", words(0, 5)), AboutItem.Text("b", words(5, 8))))
        assertEquals(listOf(words(0, 5), words(5, 5), words(10, 3)), texts(out))
        assertEquals(listOf("a", "b", "b#1"), out.map { it.key })
    }

    @Test
    fun aLinkBeforeTheTextIsCounted() {
        // The Wiktionary page: a line, a link, then a long text, which must start under the link.
        val out = cut(listOf(AboutItem.Text("a", words(0, 1)), AboutItem.Link("l", "x", "https://x"), AboutItem.Text("b", words(1, 30))))
        // 38 + 54 used, 208 left, 196 under the gap: 7 lines; then 11 to a page.
        assertEquals(listOf(1, 7, 11, 11, 1).sum(), texts(out).sumOf { it.split(" ").size })
        assertEquals(7, texts(out)[1].split(" ").size)
        assertEquals((0..30).map { "w%02d".format(it) }, texts(out).flatMap { it.split(" ") })
    }

    @Test
    fun noPageEndsOrOpensOnASingleLine() {
        // Room for one line only: the paragraph starts on the next page, whole.
        assertEquals(listOf(9, 4), texts(cut(listOf(AboutItem.Text("a", words(0, 9)), AboutItem.Text("b", words(9, 4))))).map { it.split(" ").size })
        // Room for five of six lines: four stay, two go on.
        assertEquals(listOf(5, 4, 2), texts(cut(listOf(AboutItem.Text("a", words(0, 5)), AboutItem.Text("b", words(5, 6))))).map { it.split(" ").size })
    }

    @Test
    fun afterARowOfUnknownHeightOnlyATallParagraphIsCut() {
        val out = cut(listOf(AboutItem.Llama, AboutItem.Text("a", words(0, 9)), AboutItem.Text("b", words(9, 9)), AboutItem.Text("c", words(18, 14))))
        assertEquals(listOf(9, 9, 11, 3), texts(out).map { it.split(" ").size })
    }
}
