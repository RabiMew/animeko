/*
 * Copyright (C) 2024-2026 OpenAni and contributors.
 *
 * 此源代码的使用受 GNU AFFERO GENERAL PUBLIC LICENSE version 3 许可证的约束, 可以在以下链接找到该许可证.
 * Use of this source code is governed by the GNU AGPLv3 license, which can be found at the following link.
 *
 * https://github.com/open-ani/ani/blob/main/LICENSE
 */

package me.him188.ani.app.domain.torrent.engines

import me.him188.ani.app.data.models.preference.AnitorrentConfig
import me.him188.ani.datasources.api.topic.FileSize.Companion.megaBytes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AnitorrentEngineConfigTest {
    @Test
    fun `upload and seeding are disabled`() {
        val config = AnitorrentConfig(
            uploadRateLimit = 10.megaBytes,
            shareRatioLimit = 2f,
        ).toTorrentDownloaderConfig()

        assertEquals(1024, config.uploadRateLimitBytes)
        assertEquals(0, config.shareRatioLimit)
        assertEquals(0, config.activeSeeds)
    }

    @Test
    fun `upload settings apply when upload is enabled`() {
        val config = AnitorrentConfig(
            disableUpload = false,
            uploadRateLimit = 10.megaBytes,
            shareRatioLimit = 2f,
        ).toTorrentDownloaderConfig()

        assertEquals(10.megaBytes.inBytes.toInt(), config.uploadRateLimitBytes)
        assertEquals(200, config.shareRatioLimit)
        assertEquals(4, config.activeSeeds)
    }

    @Test
    fun `changing raw upload limit does not recreate session while upload is disabled`() {
        assertFalse(
            requiresNewAnitorrentSession(
                AnitorrentConfig(disableUpload = true, uploadRateLimit = 1.megaBytes),
                AnitorrentConfig(disableUpload = true, uploadRateLimit = 2.megaBytes),
            ),
        )
    }

    @Test
    fun `changing effective upload limit recreates session while upload is enabled`() {
        assertTrue(
            requiresNewAnitorrentSession(
                AnitorrentConfig(disableUpload = false, uploadRateLimit = 1.megaBytes),
                AnitorrentConfig(disableUpload = false, uploadRateLimit = 2.megaBytes),
            ),
        )
    }

    @Test
    fun `changing extra trackers does not recreate session`() {
        assertFalse(
            requiresNewAnitorrentSession(
                AnitorrentConfig(extraTrackers = ""),
                AnitorrentConfig(extraTrackers = "udp://tracker.example:1337/announce"),
            ),
        )
    }
}
