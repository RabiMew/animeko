/*
 * Copyright (C) 2024-2026 OpenAni and contributors.
 *
 * 此源代码的使用受 GNU AFFERO GENERAL PUBLIC LICENSE version 3 许可证的约束, 可以在以下链接找到该许可证.
 * Use of this source code is governed by the GNU AGPLv3 license, which can be found at the following link.
 *
 * https://github.com/open-ani/ani/blob/main/LICENSE
 */

package me.him188.ani.app.domain.torrent

import me.him188.ani.app.data.models.preference.AnitorrentConfig
import me.him188.ani.datasources.api.topic.FileSize
import me.him188.ani.datasources.api.topic.FileSize.Companion.megaBytes
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TorrentManagerConfigTest {
    @Test
    fun `local peers are blocked when upload is disabled`() {
        assertTrue(
            shouldBlockLocalPeersForUploadLimit(
                AnitorrentConfig(disableUpload = true, uploadRateLimit = FileSize.Unspecified),
                isMetered = false,
            ),
        )
    }

    @Test
    fun `local peers are allowed when upload is unlimited`() {
        assertFalse(
            shouldBlockLocalPeersForUploadLimit(
                AnitorrentConfig(disableUpload = false, uploadRateLimit = FileSize.Unspecified),
                isMetered = false,
            ),
        )
    }

    @Test
    fun `local peers are blocked when upload has a total limit`() {
        assertTrue(
            shouldBlockLocalPeersForUploadLimit(
                AnitorrentConfig(disableUpload = false, uploadRateLimit = 2.megaBytes),
                isMetered = false,
            ),
        )
    }

    @Test
    fun `local peers are blocked by a metered network limit`() {
        assertTrue(
            shouldBlockLocalPeersForUploadLimit(
                AnitorrentConfig(
                    disableUpload = false,
                    uploadRateLimit = FileSize.Unspecified,
                    limitUploadOnMeteredNetwork = true,
                ),
                isMetered = true,
            ),
        )
    }

    @Test
    fun `local peers are allowed when metered limiting is off`() {
        assertFalse(
            shouldBlockLocalPeersForUploadLimit(
                AnitorrentConfig(
                    disableUpload = false,
                    uploadRateLimit = FileSize.Unspecified,
                    limitUploadOnMeteredNetwork = false,
                ),
                isMetered = true,
            ),
        )
    }
}
