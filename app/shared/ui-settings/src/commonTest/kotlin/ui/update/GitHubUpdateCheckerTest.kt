/*
 * Copyright (C) 2024-2026 OpenAni and contributors.
 *
 * 此源代码的使用受 GNU AFFERO GENERAL PUBLIC LICENSE version 3 许可证的约束, 可以在以下链接找到该许可证.
 * Use of this source code is governed by the GNU AGPLv3 license, which can be found at the following link.
 *
 * https://github.com/open-ani/ani/blob/main/LICENSE
 */

package me.him188.ani.app.ui.update

import me.him188.ani.app.data.network.protocol.ReleaseClass
import me.him188.ani.utils.platform.Arch
import me.him188.ani.utils.platform.Platform
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GitHubUpdateCheckerTest {
    @Test
    fun `stable release updates dev build on windows`() {
        val selection = selectGitHubUpdate(
            releases = listOf(
                release(
                    tagName = "v4.9.0-no-upload-ads-r2-1",
                    assets = listOf(asset("ani-4.9.0-windows-x86_64.zip")),
                ),
                release(
                    tagName = "v4.9.0",
                    assets = listOf(
                        asset("ani-4.9.0-windows-x86_64.zip"),
                        asset("ani-4.9.0-universal.apk"),
                    ),
                ),
            ),
            currentVersion = "4.9.0-dev-main-12345678",
            releaseClass = ReleaseClass.STABLE,
            platform = Platform.Windows(Arch.X86_64),
        )

        assertEquals("4.9.0", selection?.version)
        assertEquals(downloadUrl("ani-4.9.0-windows-x86_64.zip"), selection?.downloadUrl)
    }

    @Test
    fun `current stable version is up to date`() {
        val selection = selectGitHubUpdate(
            releases = listOf(
                release(
                    tagName = "v4.9.0",
                    assets = listOf(asset("ani-4.9.0-windows-x86_64.zip")),
                ),
            ),
            currentVersion = "4.9.0",
            releaseClass = ReleaseClass.STABLE,
            platform = Platform.Windows(Arch.X86_64),
        )

        assertNull(selection)
    }

    @Test
    fun `stable class ignores beta releases`() {
        val selection = selectGitHubUpdate(
            releases = listOf(
                release(
                    tagName = "v4.9.1-beta01",
                    assets = listOf(asset("ani-4.9.1-beta01-windows-x86_64.zip")),
                ),
            ),
            currentVersion = "4.9.0",
            releaseClass = ReleaseClass.STABLE,
            platform = Platform.Windows(Arch.X86_64),
        )

        assertNull(selection)
    }

    @Test
    fun `beta class selects beta releases`() {
        val selection = selectGitHubUpdate(
            releases = listOf(
                release(
                    tagName = "v4.9.1-beta01",
                    assets = listOf(asset("ani-4.9.1-beta01-windows-x86_64.zip")),
                ),
            ),
            currentVersion = "4.9.0",
            releaseClass = ReleaseClass.BETA,
            platform = Platform.Windows(Arch.X86_64),
        )

        assertEquals("4.9.1-beta01", selection?.version)
    }

    @Test
    fun `android uses universal apk`() {
        val selection = selectGitHubUpdate(
            releases = listOf(
                release(
                    tagName = "v4.9.1",
                    assets = listOf(asset("ani-4.9.1-universal.apk")),
                ),
            ),
            currentVersion = "4.9.0",
            releaseClass = ReleaseClass.STABLE,
            platform = Platform.Android(Arch.ARMV8A),
        )

        assertEquals(downloadUrl("ani-4.9.1-universal.apk"), selection?.downloadUrl)
    }

    @Test
    fun `release without platform asset is ignored`() {
        val selection = selectGitHubUpdate(
            releases = listOf(
                release(
                    tagName = "v4.9.1",
                    assets = listOf(asset("ani-4.9.1-universal.apk")),
                ),
                release(
                    tagName = "v4.9.0",
                    assets = listOf(asset("ani-4.9.0-windows-x86_64.zip")),
                ),
            ),
            currentVersion = "4.8.0",
            releaseClass = ReleaseClass.STABLE,
            platform = Platform.Windows(Arch.X86_64),
        )

        assertEquals("4.9.0", selection?.version)
    }

    @Test
    fun `parses github release json`() {
        val releases = parseGitHubReleases(
            """
            [
              {
                "tag_name": "v4.9.0",
                "name": "4.9.0",
                "draft": false,
                "prerelease": false,
                "published_at": "2026-12-11T00:00:00Z",
                "body": "- test",
                "assets": [
                  {
                    "name": "ani-4.9.0-windows-x86_64.zip",
                    "browser_download_url": "https://example.com/ani-4.9.0-windows-x86_64.zip"
                  }
                ]
              }
            ]
            """.trimIndent(),
        )

        assertEquals(1, releases.size)
        assertEquals("v4.9.0", releases[0].tagName)
        assertEquals("ani-4.9.0-windows-x86_64.zip", releases[0].assets[0].name)
    }

    private fun release(tagName: String, assets: List<GitHubReleaseAsset>): GitHubRelease =
        GitHubRelease(
            tagName = tagName,
            publishedAt = "2026-12-11T00:00:00Z",
            body = "- test",
            assets = assets,
        )

    private fun asset(name: String): GitHubReleaseAsset =
        GitHubReleaseAsset(name = name, browserDownloadUrl = downloadUrl(name))

    private fun downloadUrl(name: String): String = "https://example.com/$name"
}
