package suwayomi.tachidesk.manga.impl

import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.junit.jupiter.api.AfterEach
import suwayomi.tachidesk.manga.impl.download.DownloadManager
import suwayomi.tachidesk.manga.model.table.ChapterTable
import suwayomi.tachidesk.manga.model.table.MangaTable
import suwayomi.tachidesk.test.ApplicationTest
import suwayomi.tachidesk.test.clearTables
import suwayomi.tachidesk.test.createChapters
import suwayomi.tachidesk.test.createLibraryManga
import kotlin.test.Test
import kotlin.test.assertEquals

class DownloadQueueTest : ApplicationTest() {
    private fun chapterIds(): List<Int> {
        val mangaId = createLibraryManga("DOWNLOAD_QUEUE_TEST")
        createChapters(mangaId, 3, false)
        return transaction {
            ChapterTable
                .selectAll()
                .where { ChapterTable.manga eq mangaId }
                .orderBy(ChapterTable.sourceOrder)
                .map { it[ChapterTable.id].value }
        }
    }

    private fun queue() = DownloadManager.getStatus().queue.map { it.chapterId }

    @AfterEach
    fun tearDown() {
        runBlocking { DownloadManager.clear() }
        clearTables(ChapterTable, MangaTable)
    }

    @Test
    fun movingAChapterPastTheEndPutsItLast() {
        val (first, second, third) = chapterIds()
        DownloadManager.enqueue(listOf(first, second, third))

        DownloadManager.reorder(first, 99)

        assertEquals(listOf(second, third, first), queue())
    }

    @Test
    fun theSavedQueueKeepsItsOrder() {
        val (first, second, third) = chapterIds()
        DownloadManager.enqueue(listOf(first, second, third))

        DownloadManager.reorder(third, 0)
        Thread.sleep(500) // saved in the background

        assertEquals(listOf(third, first, second), DownloadManager.loadDownloadQueue())
    }

    @Test
    fun restoringKeepsTheSavedOrder() {
        val (first, second, third) = chapterIds()

        DownloadManager.enqueue(listOf(third, first, second), keepOrder = true)

        assertEquals(listOf(third, first, second), queue())
    }
}
