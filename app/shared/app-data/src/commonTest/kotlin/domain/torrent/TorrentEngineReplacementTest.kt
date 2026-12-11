/*
 * Copyright (C) 2024-2026 OpenAni and contributors.
 *
 * 此源代码的使用受 GNU AFFERO GENERAL PUBLIC LICENSE version 3 许可证的约束, 可以在以下链接找到该许可证.
 * Use of this source code is governed by the GNU AGPLv3 license, which can be found at the following link.
 *
 * https://github.com/open-ani/ani/blob/main/LICENSE
 */

package me.him188.ani.app.domain.torrent

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.io.files.Path
import me.him188.ani.app.domain.torrent.peer.PeerFilterSettings
import me.him188.ani.app.torrent.api.TorrentDownloader
import me.him188.ani.app.torrent.api.TorrentLibInfo
import me.him188.ani.app.torrent.api.TorrentSession
import me.him188.ani.app.torrent.api.files.EncodedTorrentInfo
import me.him188.ani.app.torrent.api.peer.PeerFilter
import me.him188.ani.datasources.api.source.MediaSourceLocation
import me.him188.ani.utils.io.SystemPath
import me.him188.ani.utils.io.inSystem
import me.him188.ani.utils.ktor.ScopedHttpClient
import me.him188.ani.utils.ktor.UnsafeScopedHttpClientApi
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals

class TorrentEngineReplacementTest {
    @Test
    fun `replacement is emitted before previous instance closes`() = runTest {
        val configs = MutableStateFlow(1)
        val engine = ReplacementTestEngine(configs, coroutineContext)

        assertEquals(1, engine.getDownloader().id)
        configs.value = 2

        withTimeout(5000) {
            engine.downloaderFlow.first { it?.id == 2 }
        }
        withTimeout(5000) {
            engine.firstCloseCompleted.await()
        }

        assertEquals(listOf<Int?>(2), engine.currentIdsWhenClosing)
        engine.close()
    }
}

@OptIn(UnsafeScopedHttpClientApi::class)
private object UnusedScopedHttpClient : ScopedHttpClient() {
    override fun borrow(): Ticket = error("unused")
    override fun returnClient(ticket: Ticket) = Unit
}

private class ReplacementTestEngine(
    config: Flow<Int>,
    parentCoroutineContext: CoroutineContext,
) : AbstractTorrentEngine<ReplacementTestDownloader, Int>(
    TorrentEngineType.Anitorrent,
    config,
    UnusedScopedHttpClient,
    flowOf(PeerFilterSettings.Empty),
    parentCoroutineContext,
) {
    private var nextId = 0
    val currentIdsWhenClosing = mutableListOf<Int?>()
    val firstCloseCompleted = CompletableDeferred<Unit>()

    init {
        initialized.complete(Unit)
    }

    override val location: MediaSourceLocation get() = MediaSourceLocation.Local
    override val isSupported: Boolean get() = true
    override val saveDir: SystemPath get() = Path("build/replacement-test-engine").inSystem

    override suspend fun testConnection(): Boolean = true

    override suspend fun newInstance(config: Int): ReplacementTestDownloader {
        return ReplacementTestDownloader(++nextId)
    }

    override fun shouldRecreateInstance(previous: Int, new: Int): Boolean = previous != new

    override suspend fun ReplacementTestDownloader.applyConfig(config: Int) = Unit

    override suspend fun ReplacementTestDownloader.applyPeerFilter(filter: PeerFilter) = Unit

    override fun closeInstance(downloader: ReplacementTestDownloader) {
        currentIdsWhenClosing += downloaderFlow.value?.id
        downloader.close()
        firstCloseCompleted.complete(Unit)
    }
}

private class ReplacementTestDownloader(
    val id: Int,
) : TorrentDownloader {
    override val totalStats: Flow<TorrentDownloader.Stats> get() = emptyFlow()
    override val vendor: TorrentLibInfo get() = TorrentLibInfo("test", "test", supportsStreaming = true)

    override suspend fun fetchTorrent(uri: String, timeoutSeconds: Int): EncodedTorrentInfo {
        throw UnsupportedOperationException()
    }

    override suspend fun startDownload(
        data: EncodedTorrentInfo,
        parentCoroutineContext: CoroutineContext,
    ): TorrentSession {
        throw UnsupportedOperationException()
    }

    override fun getSaveDirForTorrent(data: EncodedTorrentInfo): SystemPath {
        return Path("build/replacement-test-engine").inSystem
    }

    override fun listSaves(): List<SystemPath> = emptyList()

    override fun close() = Unit
}
