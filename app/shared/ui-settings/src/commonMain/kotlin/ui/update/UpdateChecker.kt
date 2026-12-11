/*
 * Copyright (C) 2024-2026 OpenAni and contributors.
 *
 * 此源代码的使用受 GNU AFFERO GENERAL PUBLIC LICENSE version 3 许可证的约束, 可以在以下链接找到该许可证.
 * Use of this source code is governed by the GNU AGPLv3 license, which can be found at the following link.
 *
 * https://github.com/open-ani/ani/blob/main/LICENSE
 */

package me.him188.ani.app.ui.update

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import me.him188.ani.app.data.network.protocol.ReleaseClass
import me.him188.ani.app.platform.currentAniBuildConfig
import me.him188.ani.app.tools.TimeFormatter
import me.him188.ani.utils.coroutines.withExceptionCollector
import me.him188.ani.utils.ktor.getPlatformKtorEngine
import me.him188.ani.utils.logging.error
import me.him188.ani.utils.logging.info
import me.him188.ani.utils.logging.logger
import me.him188.ani.utils.platform.Platform
import me.him188.ani.utils.platform.currentPlatform
import me.him188.ani.utils.platform.isAndroidTv
import kotlin.time.Instant

/**
 * @param serverUrls GitHub repository API bases, tried in order. End-to-end tests point this at a local mock server.
 */
class UpdateChecker(
    private val serverUrls: List<String> = DEFAULT_SERVER_URLS,
) {
    /**
     * 检查是否有更新的版本. 返回最新版本的信息, 或者 `null` 表示没有新版本.
     */
    suspend fun checkLatestVersion(
        releaseClass: ReleaseClass,
        currentVersion: String = currentAniBuildConfig.versionName,
    ): NewVersion? {
        require(serverUrls.isNotEmpty()) { "serverUrls must not be empty" }
        HttpClient(getPlatformKtorEngine()) {
            expectSuccess = true
        }.use { client ->
            withExceptionCollector {
                for (baseUrl in serverUrls) {
                    try {
                        return client.getVersionFromGitHub(baseUrl, currentVersion, releaseClass).also {
                            logger.info { "Got latest version from $baseUrl: ${it?.name}" }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        collect(e)
                    }
                }
                val finalException = getLast()!!
                if (finalException !is IOException) {
                    logger.error(finalException) { "Failed to get latest version" }
                }
                throwLast()
            }
        }
    }

    private suspend fun HttpClient.getVersionFromGitHub(
        baseUrl: String,
        currentVersion: String = currentAniBuildConfig.versionName,
        releaseClass: ReleaseClass,
    ): NewVersion? {
        val releases = get("${baseUrl.trimEnd('/')}/releases") {
            parameter("per_page", 30)
            header(HttpHeaders.Accept, "application/vnd.github+json")
            header(HttpHeaders.UserAgent, "animeko-update-checker/${currentAniBuildConfig.versionName}")
        }.bodyAsText().let(::parseGitHubReleases)

        val selection = selectGitHubUpdate(
            releases = releases,
            currentVersion = currentVersion,
            releaseClass = releaseClass,
            platform = currentPlatform(),
        ) ?: return null

        return NewVersion(
            name = selection.version,
            changelogs = selection.changelogs.map {
                Changelog(
                    version = it.version,
                    publishedAt = formatTime(it.publishTime),
                    changes = it.content,
                )
            },
            downloadUrlAlternatives = listOf(selection.downloadUrl),
            publishedAt = formatTime(selection.publishedAt),
        )
    }

    companion object {
        private val logger = logger<UpdateChecker>()

        val DEFAULT_SERVER_URLS = listOf(
            "https://api.github.com/repos/RabiMew/animeko",
        )

        private fun formatTime(
            seconds: Long,
        ): String = kotlin.runCatching { TimeFormatter().format(seconds * 1000) }.getOrElse { seconds.toString() }
    }
}

@Serializable
internal data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerialName("published_at") val publishedAt: String? = null,
    val assets: List<GitHubReleaseAsset> = emptyList(),
)

@Serializable
internal data class GitHubReleaseAsset(
    val name: String,
    @SerialName("browser_download_url") val browserDownloadUrl: String,
)

internal data class GitHubUpdateChangelog(
    val version: String,
    val publishTime: Long,
    val content: String,
)

internal data class GitHubUpdateSelection(
    val version: String,
    val downloadUrl: String,
    val publishedAt: Long,
    val changelogs: List<GitHubUpdateChangelog>,
)

internal fun parseGitHubReleases(body: String): List<GitHubRelease> =
    updateCheckerJson.decodeFromString(body)

internal fun selectGitHubUpdate(
    releases: List<GitHubRelease>,
    currentVersion: String,
    releaseClass: ReleaseClass,
    platform: Platform,
): GitHubUpdateSelection? {
    val current = parseComparableVersion(currentVersion, strict = false) ?: return null

    data class Candidate(
        val version: ComparableVersion,
        val assetUrl: String,
        val publishedAt: Long,
        val body: String,
    )

    val candidates = releases.asSequence()
        .filterNot { it.draft }
        .mapNotNull { release ->
            val version = parseComparableVersion(release.tagName, strict = true) ?: return@mapNotNull null
            if (!version.releaseClass.moreStableThan(releaseClass)) return@mapNotNull null
            if (version <= current) return@mapNotNull null

            val assetUrl = selectAssetUrl(release, version.normalized, platform) ?: return@mapNotNull null
            Candidate(
                version = version,
                assetUrl = assetUrl,
                publishedAt = parseGitHubTime(release.publishedAt),
                body = release.body.orEmpty(),
            )
        }
        .sortedByDescending { it.version }
        .toList()

    val latest = candidates.firstOrNull() ?: return null
    return GitHubUpdateSelection(
        version = latest.version.normalized,
        downloadUrl = latest.assetUrl,
        publishedAt = latest.publishedAt,
        changelogs = candidates.take(10).map {
            GitHubUpdateChangelog(
                version = it.version.normalized,
                publishTime = it.publishedAt,
                content = it.body,
            )
        },
    )
}

internal fun selectAssetUrl(
    release: GitHubRelease,
    version: String,
    platform: Platform,
): String? {
    val expectedNames = expectedAssetNames(version, platform)
    return release.assets.firstOrNull { asset ->
        asset.browserDownloadUrl.isNotBlank() &&
                expectedNames.any { expected -> asset.name.equals(expected, ignoreCase = true) }
    }?.browserDownloadUrl
}

private fun expectedAssetNames(version: String, platform: Platform): List<String> = when (platform) {
    is Platform.Android -> {
        if (platform.isTv) {
            listOf(
                "ani-tv-$version-universal.apk",
                "ani-tv-$version-${platform.arch.displayName}.apk",
            )
        } else {
            listOf(
                "ani-$version-universal.apk",
                "ani-$version-${platform.arch.displayName}.apk",
            )
        }
    }

    Platform.Ios -> emptyList()
    is Platform.Windows -> listOf("ani-$version-windows-${platform.arch.displayName}.zip")
    is Platform.MacOS -> listOf(
        "ani-$version-macos-${platform.arch.displayName}.dmg",
        "ani-$version-macos-${platform.arch.displayName}.zip",
    )

    is Platform.Linux -> listOf("ani-$version-linux-x86_64.appimage")
}

internal enum class VersionChannel(val rank: Int) {
    DEV(0),
    ALPHA(1),
    BETA(2),
    RC(3),
    STABLE(4),
}

internal data class ComparableVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val channel: VersionChannel,
    val channelNumber: Int,
) : Comparable<ComparableVersion> {
    val normalized: String
        get() = buildString {
            append(major).append('.').append(minor).append('.').append(patch)
            if (channel != VersionChannel.STABLE) {
                append('-').append(channel.name.lowercase()).append(channelNumber.toString().padStart(2, '0'))
            }
        }

    val releaseClass: ReleaseClass
        get() = when (channel) {
            VersionChannel.DEV, VersionChannel.ALPHA -> ReleaseClass.ALPHA
            VersionChannel.BETA -> ReleaseClass.BETA
            VersionChannel.RC -> ReleaseClass.RC
            VersionChannel.STABLE -> ReleaseClass.STABLE
        }

    override fun compareTo(other: ComparableVersion): Int = compareValuesBy(
        this, other,
        ComparableVersion::major,
        ComparableVersion::minor,
        ComparableVersion::patch,
        { it.channel.rank },
        { it.channelNumber },
    )
}

private val versionRegex = Regex("""^v?(\d+)\.(\d+)\.(\d+)(?:-([0-9A-Za-z.-]+))?$""")
private val channelRegex = Regex("""^(alpha|beta|rc)(\d+)$""")

internal fun parseComparableVersion(version: String, strict: Boolean): ComparableVersion? {
    val match = versionRegex.matchEntire(version) ?: return null
    val metadata = match.groups[4]?.value
    val channel: VersionChannel
    val channelNumber: Int
    if (metadata == null) {
        channel = VersionChannel.STABLE
        channelNumber = 0
    } else {
        val channelMatch = channelRegex.matchEntire(metadata.lowercase())
        if (channelMatch == null) {
            if (strict) return null
            channel = VersionChannel.DEV
            channelNumber = 0
        } else {
            channel = when (channelMatch.groupValues[1]) {
                "alpha" -> VersionChannel.ALPHA
                "beta" -> VersionChannel.BETA
                else -> VersionChannel.RC
            }
            channelNumber = channelMatch.groupValues[2].toInt()
        }
    }

    return ComparableVersion(
        major = match.groupValues[1].toInt(),
        minor = match.groupValues[2].toInt(),
        patch = match.groupValues[3].toInt(),
        channel = channel,
        channelNumber = channelNumber,
    )
}

private fun parseGitHubTime(value: String?): Long =
    value?.let { runCatching { Instant.parse(it).epochSeconds }.getOrNull() } ?: 0L

internal fun Platform.updateClientPlatform(): String =
    if (isAndroidTv()) "androidtv" else name.lowercase()

private val updateCheckerJson = Json {
    ignoreUnknownKeys = true
}
