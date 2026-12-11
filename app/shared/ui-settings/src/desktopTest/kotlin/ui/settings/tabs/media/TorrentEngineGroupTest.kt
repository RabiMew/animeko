/*
 * Copyright (C) 2024-2026 OpenAni and contributors.
 *
 * 此源代码的使用受 GNU AFFERO GENERAL PUBLIC LICENSE version 3 许可证的约束, 可以在以下链接找到该许可证.
 * Use of this source code is governed by the GNU AGPLv3 license, which can be found at the following link.
 *
 * https://github.com/open-ani/ani/blob/main/LICENSE
 */

package me.him188.ani.app.ui.settings.tabs.media

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import me.him188.ani.app.data.models.preference.AnitorrentConfig
import me.him188.ani.app.ui.foundation.ProvideCompositionLocalsForPreview
import me.him188.ani.app.ui.framework.runAniComposeUiTest
import me.him188.ani.app.ui.settings.SettingsTab
import me.him188.ani.app.ui.settings.framework.SettingsState
import me.him188.ani.app.ui.settings.framework.rememberTestSettingsState
import me.him188.ani.utils.platform.annotations.TestOnly
import kotlin.test.Test

@OptIn(TestOnly::class)
class TorrentEngineGroupTest {
    private fun ComposeUiTest.showGroup(initial: AnitorrentConfig): () -> AnitorrentConfig {
        lateinit var state: SettingsState<AnitorrentConfig>
        setContent {
            ProvideCompositionLocalsForPreview {
                SettingsTab {
                    state = rememberTestSettingsState(initial)
                    TorrentEngineGroup(state)
                }
            }
        }
        return { state.value }
    }

    private fun hasSetProgressAction() = SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)

    private fun ComposeUiTest.sliderIn(itemTag: String) =
        onNode(hasSetProgressAction() and hasAnyAncestor(hasTestTag(itemTag)), useUnmergedTree = true)

    @Test
    fun `disabling upload disables sharing controls`() = runAniComposeUiTest {
        val settings = showGroup(AnitorrentConfig.Default.copy(disableUpload = false))

        sliderIn(TorrentEngineTestTags.UPLOAD_RATE_LIMIT).assertIsEnabled()
        sliderIn(TorrentEngineTestTags.SHARE_RATIO_LIMIT).assertIsEnabled()

        onNodeWithTag(TorrentEngineTestTags.DISABLE_UPLOAD).performClick()
        waitUntil { settings().disableUpload }

        sliderIn(TorrentEngineTestTags.UPLOAD_RATE_LIMIT).assertIsNotEnabled()
        sliderIn(TorrentEngineTestTags.SHARE_RATIO_LIMIT).assertIsNotEnabled()
    }

    @Test
    fun `allowing upload enables sharing controls`() = runAniComposeUiTest {
        val settings = showGroup(AnitorrentConfig.Default)

        sliderIn(TorrentEngineTestTags.UPLOAD_RATE_LIMIT).assertIsNotEnabled()
        sliderIn(TorrentEngineTestTags.SHARE_RATIO_LIMIT).assertIsNotEnabled()

        onNodeWithTag(TorrentEngineTestTags.DISABLE_UPLOAD).performClick()
        waitUntil { !settings().disableUpload }

        sliderIn(TorrentEngineTestTags.UPLOAD_RATE_LIMIT).assertIsEnabled()
        sliderIn(TorrentEngineTestTags.SHARE_RATIO_LIMIT).assertIsEnabled()
    }
}
