package suwayomi.tachidesk.manga.impl

/*
 * Copyright (C) Contributors to the Suwayomi project
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.source.model.MangasPage
import io.github.reactivecircus.cache4k.Cache
import suwayomi.tachidesk.graphql.types.FilterChange
import kotlin.time.Duration.Companion.minutes

/** Keeps what sources answered to recent searches. Failed searches are not kept. */
object SearchCache {
    // the source instance is part of the key, so a reloaded source (settings, update) is asked again
    private data class Key(
        val source: Source,
        val page: Int,
        val query: String,
        val filters: List<FilterChange>?,
    )

    // shortcut: fixed lifetime and size, no way to force a refresh; make them settings if that is needed
    private val cache =
        Cache
            .Builder<Key, MangasPage>()
            .expireAfterWrite(15.minutes)
            .maximumCacheSize(1000)
            .build()

    suspend fun get(
        source: Source,
        page: Int,
        query: String,
        filters: List<FilterChange>?,
        fetch: suspend () -> MangasPage,
    ): MangasPage {
        // the local source reads from disk, where new files must show up at once
        if (source.id == LocalSource.ID) return fetch()

        return cache.get(Key(source, page, query, filters)) { fetch() }
    }
}
