/*
 * Copyright (C) 2024-2026 OpenAni and contributors.
 *
 * 此源代码的使用受 GNU AFFERO GENERAL PUBLIC LICENSE version 3 许可证的约束, 可以在以下链接找到该许可证.
 * Use of this source code is governed by the GNU AGPLv3 license, which can be found at the following link.
 *
 * https://github.com/open-ani/ani/blob/main/LICENSE
 */

package me.him188.ani.app.domain.episode

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import me.him188.ani.app.data.models.bangumi.BangumiSyncState
import me.him188.ani.app.data.models.subject.SubjectCollectionCounts
import me.him188.ani.app.data.network.BatchSubjectRelations
import me.him188.ani.app.data.network.SubjectService
import me.him188.ani.client.models.AniCollectionType
import me.him188.ani.client.models.AniSubjectCollection
import me.him188.ani.client.models.AniSubjectRecommendation
import me.him188.ani.client.models.AniSubjectStats
import me.him188.ani.client.models.AniUpdateSubjectCollectionRequest
import kotlin.test.Test
import kotlin.test.assertEquals

class GetSubjectRecommendationUseCaseTest {
    @Test
    fun `external uri recommendations are filtered`() = runTest {
        val service = object : SubjectService {
            override suspend fun getSubjectCollections(
                type: AniCollectionType?,
                offset: Int,
                limit: Int
            ): List<AniSubjectCollection> = error("unused")

            override suspend fun getSubjectCollection(subjectId: Int): AniSubjectCollection? = error("unused")

            override suspend fun getSubjectRelations(
                subjectId: Int,
                withCharacterActors: Boolean
            ): BatchSubjectRelations = error("unused")

            override fun subjectCollectionById(subjectId: Int): Flow<AniSubjectCollection?> = error("unused")

            override suspend fun patchSubjectCollection(
                subjectId: Int,
                payload: AniUpdateSubjectCollectionRequest
            ): AniSubjectStats = error("unused")

            override suspend fun deleteSubjectCollection(subjectId: Int) = error("unused")

            override suspend fun getSubjectRecommendations(
                subjectId: Int,
                limit: Int
            ): List<AniSubjectRecommendation> = listOf(
                recommendation(subjectId = 1, uri = null),
                recommendation(subjectId = null, uri = "https://example.invalid/ad"),
            )

            override fun subjectCollectionCountsFlow(): Flow<SubjectCollectionCounts> = error("unused")

            override suspend fun performBangumiFullSync() = error("unused")

            override suspend fun getBangumiFullSyncState(): BangumiSyncState? = error("unused")
        }

        val result = GetSubjectRecommendationUseCaseImpl(service)(1)

        assertEquals(listOf(1L), result.map { it.subjectId })
    }

    private fun recommendation(subjectId: Long?, uri: String?) = AniSubjectRecommendation(
        subjectName = "name",
        subjectNameCn = "name cn",
        imageUrl = "https://example.invalid/image.jpg",
        desc1 = "desc1",
        desc2 = "desc2",
        subjectId = subjectId,
        uri = uri,
    )
}
