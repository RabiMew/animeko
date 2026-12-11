/*
 * Copyright (C) 2024-2026 OpenAni and contributors.
 *
 * 此源代码的使用受 GNU AFFERO GENERAL PUBLIC LICENSE version 3 许可证的约束, 可以在以下链接找到该许可证.
 * Use of this source code is governed by the GNU AGPLv3 license, which can be found at the following link.
 *
 * https://github.com/open-ani/ani/blob/main/LICENSE
 */

package me.him188.ani.app.torrent.anitorrent

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import me.him188.ani.app.torrent.anitorrent.session.AnitorrentDownloadSession
import me.him188.ani.app.torrent.anitorrent.test.TestAnitorrentTorrentDownloader
import me.him188.ani.app.torrent.api.HttpFileDownloader
import me.him188.ani.utils.io.inSystem
import me.him188.ani.utils.io.toKtPath
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RemovalAlertNameMatchingTest {
    @TempDir
    lateinit var dir: File

    @Test
    fun `metadata name replaces magnet display name for removal alerts`() = runBlocking {
        val parent = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val downloader = TestAnitorrentTorrentDownloader(
            rootDataDirectory = dir.toKtPath().inSystem,
            httpFileDownloader = object : HttpFileDownloader {
                override suspend fun download(url: String): ByteArray = byteArrayOf()
                override fun close() {}
            },
            parentCoroutineContext = parent.coroutineContext,
        )

        try {
            val displayName = "Display Name"
            val infoHash = "0123456789abcdef0123456789abcdef01234567"
            val data = downloader.fetchTorrent("magnet:?xt=urn:btih:$infoHash&dn=Display+Name")
            val session = downloader.startDownload(data, parent.coroutineContext) as AnitorrentDownloadSession

            assertTrue(session.matchesRemovalAlertName(displayName))
            assertTrue(session.matchesRemovalAlertName(infoHash))

            downloader.dispatchToFirstSession { it.onMetadataReceived() }

            assertTrue(session.matchesRemovalAlertName("test"))
            assertFalse(session.matchesRemovalAlertName(displayName))
            assertFalse(session.matchesRemovalAlertName(infoHash))
        } finally {
            downloader.close()
            parent.cancel()
        }
    }
}
