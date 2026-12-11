/*
 * Copyright (C) 2024-2026 OpenAni and contributors.
 *
 * 此源代码的使用受 GNU AFFERO GENERAL PUBLIC LICENSE version 3 许可证的约束, 可以在以下链接找到该许可证.
 * Use of this source code is governed by the GNU AGPLv3 license, which can be found at the following link.
 *
 * https://github.com/open-ani/ani/blob/main/LICENSE
 */

package me.him188.ani.app.domain.torrent

import me.him188.ani.app.torrent.api.peer.PeerInfo
import me.him188.ani.datasources.api.topic.FileSize
import me.him188.ani.datasources.api.topic.FileSize.Companion.bytes
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PeerLocalNetworkFilterTest {
    @Test
    fun `local ipv4 peers are blocked`() {
        assertBlocked("10.1.2.3")
        assertBlocked("172.16.1.2")
        assertBlocked("172.31.255.255")
        assertBlocked("192.168.1.2")
        assertBlocked("169.254.1.2")
        assertBlocked("127.0.0.1")
        assertBlocked("100.64.1.2")
    }

    @Test
    fun `local ipv6 peers are blocked`() {
        assertBlocked("::1")
        assertBlocked("fc00::1")
        assertBlocked("fe80::1")
        assertBlocked("fec0::1")
    }

    @Test
    fun `public peers are accepted`() {
        assertAccepted("8.8.8.8")
        assertAccepted("172.15.1.2")
        assertAccepted("172.32.1.2")
        assertAccepted("100.63.255.255")
        assertAccepted("100.128.1.2")
        assertAccepted("2001:4860:4860::8888")
    }

    private fun assertBlocked(address: String) {
        assertTrue(PeerLocalNetworkFilter.shouldBlock(peer(address)), address)
    }

    private fun assertAccepted(address: String) {
        assertFalse(PeerLocalNetworkFilter.shouldBlock(peer(address)), address)
    }

    private fun peer(address: String): PeerInfo = object : PeerInfo {
        override val handle: Long get() = 0
        override val id: CharArray get() = CharArray(20)
        override val client: String get() = ""
        override val ipAddr: String get() = address
        override val ipPort: Int get() = 6881
        override val progress: Float get() = 0f
        override val totalDownload: FileSize get() = 0.bytes
        override val totalUpload: FileSize get() = 0.bytes
        override val flags: Long get() = 0
    }
}
