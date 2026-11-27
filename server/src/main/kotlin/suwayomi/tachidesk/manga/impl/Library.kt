package suwayomi.tachidesk.manga.impl

/*
 * Copyright (C) Contributors to the Suwayomi project
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import suwayomi.tachidesk.manga.model.table.MangaTable
import suwayomi.tachidesk.manga.model.table.MangaUserTable

object Library {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun handleMangaThumbnail(mangaId: Int) {
        scope.launch {
            val sourceId =
                transaction {
                    MangaTable
                        .select(MangaTable.sourceReference)
                        .where { MangaTable.id eq mangaId }
                        .firstOrNull()
                        ?.get(MangaTable.sourceReference)
                } ?: return@launch // the manga was deleted in the meantime
            val inLibrary =
                transaction {
                    MangaUserTable
                        .select(MangaUserTable.id)
                        .where { MangaUserTable.manga eq mangaId and (MangaUserTable.inLibrary eq true) }
                        .any()
                }

            if (sourceId == LocalSource.ID) {
                return@launch
            }

            try {
                if (inLibrary) {
                    ThumbnailDownloadHelper.download(mangaId)
                } else {
                    ThumbnailDownloadHelper
                        .delete(mangaId)
                }
            } catch (e: Exception) {
                // ignore
            }
        }
    }
}
