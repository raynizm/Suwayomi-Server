package suwayomi.tachidesk.manga.impl

/*
 * Copyright (C) Contributors to the Suwayomi project
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TitleMatchTest {
    private fun matches(
        query: String,
        title: String,
    ) = assertTrue(TitleMatch.matches(title, query), "'$query' should match '$title'")

    private fun rejects(
        query: String,
        title: String,
    ) = assertFalse(TitleMatch.matches(title, query), "'$query' should not match '$title'")

    @Test
    fun `every word of the query must be in the title`() {
        matches("one piece", "One Piece")
        matches("one piece", "ONE PIECE - Digital Colored")
        matches("one piece", "A Piece of the One")
        rejects("one piece", "Piece")
        rejects("one piece", "ONE-HURRICANE 6.5")
        rejects("one piece", "Roronoa Zoro Falls Into the Sea")
    }

    @Test
    fun `a word may be typed partly but not found inside another word`() {
        matches("one pie", "One Piece")
        rejects("one piece", "Someone's Masterpiece")
    }

    @Test
    fun `spacing, punctuation and accents do not matter`() {
        matches("one piece", "One-Piece")
        matches("one piece", "Onepiece Party")
        matches("pokemon", "Pokémon Adventures")
        matches("frierens", "Frieren's Journey")
    }

    @Test
    fun `scripts written without spaces match anywhere`() {
        matches("ピース", "ワンピース")
        rejects("ナルト", "ワンピース")
    }

    @Test
    fun `an empty query, a link or an id lookup keeps everything`() {
        matches("", "Anything")
        matches("  ", "Anything")
        matches("https://example.com/title/123", "Anything")
        matches("id:123", "Anything")
        matches("!!!", "Anything")
    }
}
