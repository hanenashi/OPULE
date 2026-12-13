package dev.hanenashi.opule.nativeapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GallerySelectionTest {
    private val files = (1..6).map { number -> file(number) }

    @Test
    fun reverseRangeKeepsExistingOrderAndDeduplicates() {
        val start = GallerySelection().toggle("1").toggle("5")
        val expanded = start.extend(files, "2")
        assertEquals(listOf("1", "5", "4", "3", "2"), expanded.ids)
        val edited = expanded.toggle("5").toggle("5")
        assertEquals(listOf("1", "4", "3", "2", "5"), edited.resolve(files).map { it.id })
    }

    @Test
    fun copiesTemplatesInSelectionOrderAndRefusesMissingFields() {
        val chosen = GallerySelection().toggle("4").toggle("1").resolve(files)
        assertEquals("${OPU}p/4.png\r\n${OPU}p/1.png", GalleryFormat.URL.render(chosen))
        assertEquals("markdown 4\r\nmarkdown 1", GalleryFormat.MARKDOWN.render(chosen))
        assertEquals("<img 4><br><br>\r\n<img 1>", GalleryFormat.IMAGE.render(chosen))
        assertNull(GalleryFormat.LINK.render(chosen))
        assertNull(GalleryFormat.URL.render(emptyList()))
    }

    @Test
    fun appendsPagesWithoutDuplicatesOrMovingLoadedItems() {
        val current = GalleryState.Ready(files.take(3), loadingMore = true, nextPage = 2)
        val next = GalleryState.Ready(files.drop(2), page = 2, nextPage = 3)
        assertEquals(GalleryState.Ready(files, page = 2, nextPage = 3), current.append(next))
    }

    private fun file(number: Int): GalleryFile = GalleryFile(
        number.toString(), "${OPU}p/$number.png", null, "$number.png", "png",
        mapOf(
            GalleryFormat.MARKDOWN to "markdown $number",
            GalleryFormat.IMAGE to "<img $number>",
        ),
    )
}
