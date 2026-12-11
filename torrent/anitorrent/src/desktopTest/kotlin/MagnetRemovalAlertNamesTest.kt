/*
 * Copyright (C) 2024-2026 OpenAni and contributors.
 *
 * 此源代码的使用受 GNU AFFERO GENERAL PUBLIC LICENSE version 3 许可证的约束, 可以在以下链接找到该许可证.
 * Use of this source code is governed by the GNU AGPLv3 license, which can be found at the following link.
 *
 * https://github.com/open-ani/ani/blob/main/LICENSE
 */

package me.him188.ani.app.torrent.anitorrent

import kotlin.test.Test
import kotlin.test.assertEquals

class MagnetRemovalAlertNamesTest {
    @Test
    fun `hex info hash and display name are removal alert names`() {
        assertEquals(
            setOf(
                "0123456789abcdef0123456789abcdef01234567",
                "One Piece 第 01",
            ),
            magnetRemovalAlertNames(
                "magnet:?xt=urn:btih:0123456789ABCDEF0123456789ABCDEF01234567&dn=One+Piece+%E7%AC%AC+01",
            ),
        )
    }

    @Test
    fun `base32 info hash is converted to alert hex`() {
        assertEquals(
            setOf("0000000000000000000000000000000000000000"),
            magnetRemovalAlertNames("magnet:?xt=urn:btih:AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"),
        )
    }

    @Test
    fun `numbered xt and btmh sha256 are removal alert names`() {
        val sha256 = "0".repeat(64)
        assertEquals(
            setOf(sha256),
            magnetRemovalAlertNames("magnet:?xt.1=urn:btmh:1220$sha256"),
        )
    }
}
