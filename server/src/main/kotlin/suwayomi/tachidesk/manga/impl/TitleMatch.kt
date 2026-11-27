package suwayomi.tachidesk.manga.impl

/*
 * Copyright (C) Contributors to the Suwayomi project
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

import java.text.Normalizer

/** Sources search loosely, so results are checked against the words that were typed. */
object TitleMatch {
    // some sources look a manga up by link or by "id:123", which no title contains
    private val lookup = Regex("""^\s*(\w+://|\w+:\S+\s*$)""")
    private val latinAccents = Regex("""[̀-ͯ]""")
    private val apostrophes = Regex("""['’]""")
    private val separators = Regex("""[^\p{L}\p{M}\p{N}]+""")
    private val unspacedScripts = Regex("""[\p{IsHan}\p{IsHiragana}\p{IsKatakana}\p{IsHangul}\p{IsThai}]""")

    private fun words(text: String): List<String> {
        val plain =
            Normalizer
                .normalize(text, Normalizer.Form.NFD)
                .replace(latinAccents, "")
                .replace(apostrophes, "")
                .lowercase()

        return Normalizer.normalize(plain, Normalizer.Form.NFC).split(separators).filter { it.isNotEmpty() }
    }

    // shortcut: titles only, so a manga listed under another name is dropped
    fun matches(
        title: String,
        query: String,
    ): Boolean {
        if (lookup.containsMatchIn(query)) return true

        val wanted = words(query)
        val found = words(title)
        val joined = wanted.joinToString("")

        return found.any { it.startsWith(joined) } ||
            wanted.all { word ->
                if (unspacedScripts.containsMatchIn(word)) {
                    found.any { word in it }
                } else {
                    found.any { it.startsWith(word) }
                }
            }
    }
}
