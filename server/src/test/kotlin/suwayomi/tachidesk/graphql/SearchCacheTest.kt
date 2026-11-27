package suwayomi.tachidesk.graphql

/*
 * Copyright (C) Contributors to the Suwayomi project
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import org.junit.jupiter.api.AfterEach
import suwayomi.tachidesk.manga.impl.util.source.GetSource
import suwayomi.tachidesk.manga.impl.util.source.StubSource
import suwayomi.tachidesk.manga.model.table.MangaTable
import suwayomi.tachidesk.test.GraphQLTest
import suwayomi.tachidesk.test.clearTables
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchCacheTest : GraphQLTest() {
    private val sourceId = 4242L

    private class CountingSource(
        id: Long,
        var fail: Boolean = false,
    ) : StubSource(id) {
        var calls = 0
        var titles: List<String>? = null

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage {
            calls++
            if (fail) throw Exception("site down")
            val mangas =
                (titles ?: listOf(query)).map { name ->
                    SManga.create().apply {
                        url = "/$name/$page"
                        title = name
                    }
                }
            return MangasPage(mangas, false)
        }
    }

    private fun register(fail: Boolean = false) = CountingSource(sourceId, fail).also { GetSource.registerSource(sourceId to it) }

    private fun search(
        query: String,
        page: Int = 1,
    ) = graphql(
        """
        mutation(${'$'}input: FetchSourceMangaInput!) {
            fetchSourceManga(input: ${'$'}input) {
                mangas {
                    title
                }
            }
        }
        """.trimIndent(),
        mapOf("input" to mapOf("source" to sourceId.toString(), "type" to "SEARCH", "page" to page, "query" to query)),
    )

    @AfterEach
    fun cleanup() {
        GetSource.unregisterSource(sourceId)
        clearTables(MangaTable)
    }

    @Test
    fun `repeating a search does not ask the source again`() {
        val source = register()

        search("one").assertNoErrors()
        val second = search("one")

        second.assertNoErrors()
        assertEquals(1, (second.dataPath("fetchSourceManga", "mangas") as List<*>).size)
        assertEquals(1, source.calls)
    }

    @Test
    fun `another query or page asks the source`() {
        val source = register()

        search("one")
        search("two")
        search("one", page = 2)

        assertEquals(3, source.calls)
    }

    @Test
    fun `a reloaded source is asked again`() {
        register()
        search("one")

        GetSource.unregisterSource(sourceId)
        val reloaded = register()
        search("one")

        assertEquals(1, reloaded.calls)
    }

    @Test
    fun `results without the searched words are dropped`() {
        val source = register()
        source.titles = listOf("One Piece", "Naruto")

        val response = search("one piece")

        response.assertNoErrors()
        val mangas = response.dataPath("fetchSourceManga", "mangas") as List<*>
        assertEquals(listOf(mapOf("title" to "One Piece")), mangas)
    }

    @Test
    fun `a failed search is not cached`() {
        val source = register(fail = true)
        search("one")
        source.fail = false

        search("one").assertNoErrors()

        assertEquals(2, source.calls)
    }
}
