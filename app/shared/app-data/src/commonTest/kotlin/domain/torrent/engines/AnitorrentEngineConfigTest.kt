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

class AnitorrentEngineConfigTest {
    @Test
    fun `upload and seeding are disabled`() {
        val config = AnitorrentConfig(
            uploadRateLimit = 10.megaBytes,
            shareRatioLimit = 2f,
        ).toTorrentDownloaderConfig()

        assertEquals(1024, config.uploadRateLimitBytes)
        assertEquals(0, config.shareRatioLimit)
    }
}
