package com.example

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.game.GameViewModel
import com.example.game.ui.AuthScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "land-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setupClock() {
        composeTestRule.mainClock.autoAdvance = false
    }

    private fun pumpUi(frames: Int = 5) {
        repeat(frames) {
            composeTestRule.mainClock.advanceTimeByFrame()
        }
    }

    @Test
    fun readAppNameFromContext() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Tiên Kiếm Ký", appName)
    }

    @Test
    fun authScreenShowsGoogleSignInButton() {
        composeTestRule.setContent {
            MyApplicationTheme {
                AuthScreen(onAuthSuccess = {})
            }
        }
        pumpUi()
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
    }

    @Test
    fun classSelectionAndHudControlsFlow() {
        val vm = GameViewModel()
        composeTestRule.setContent {
            MyApplicationTheme {
                TienKiemKyApp(gameViewModel = vm)
            }
        }
        pumpUi()

        composeTestRule.onNodeWithTag("select_kiem_tu").assertIsDisplayed()
        composeTestRule.onNodeWithTag("select_ma_tu").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("class_lock_notice").assertIsDisplayed()
        pumpUi()

        composeTestRule.onNodeWithTag("start_game_button").assertIsDisplayed().performClick()
        pumpUi()

        composeTestRule.onNodeWithTag("open_profile_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_upgrade_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_bag_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("move_left_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("move_right_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("jump_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attack_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("skill_1_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("locked_skill_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("locked_skill_3").assertIsDisplayed()

        composeTestRule.onNodeWithTag("skill_1_button").performClick()
        pumpUi()
        composeTestRule.onNodeWithText("10s").assertIsDisplayed()

        composeTestRule.onNodeWithTag("locked_skill_1").performClick()
        pumpUi()
        composeTestRule.onNodeWithText("Ô kỹ năng", substring = true).assertIsDisplayed()
    }

    @Test
    fun collapsibleQuestProfileTabsAndMapSwitchFlow() {
        val vm = GameViewModel()
        composeTestRule.setContent {
            MyApplicationTheme {
                TienKiemKyApp(gameViewModel = vm)
            }
        }
        pumpUi()
        composeTestRule.onNodeWithTag("start_game_button").performClick()
        pumpUi()

        // Collapse and expand quest tracker
        composeTestRule.onNodeWithText("Nói chuyện với Sư Phụ", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("quest_tracker_toggle").performClick()
        pumpUi(12)
        composeTestRule.onNodeWithText("NV: Khởi Đầu Tu Tiên", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("quest_tracker_toggle").performClick()
        pumpUi(12)
        composeTestRule.onNodeWithText("Nói chuyện với Sư Phụ", substring = true).assertIsDisplayed()

        // Open Profile Modal and verify all 5 base stats, locked class badge & equipment slots
        composeTestRule.onNodeWithTag("open_profile_button").performClick()
        pumpUi(20)
        composeTestRule.onNodeWithTag("profile_modal").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cố định").assertIsDisplayed()
        composeTestRule.onNodeWithText("CHỈ SỐ NHÂN VẬT").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("500 / 500").assertCountEquals(2)
        composeTestRule.onNodeWithText("Sức Đánh").assertIsDisplayed()
        composeTestRule.onNodeWithText("20").assertIsDisplayed()
        composeTestRule.onNodeWithText("Chí Mạng").assertIsDisplayed()
        composeTestRule.onNodeWithText("1%").assertIsDisplayed()
        composeTestRule.onNodeWithText("Giáp").assertIsDisplayed()
        composeTestRule.onNodeWithText("10").assertIsDisplayed()
        composeTestRule.onNodeWithText("TRANG BỊ ĐANG MẶC").assertIsDisplayed()
        composeTestRule.onNodeWithText("Thanh Vân Mộc Kiếm").assertIsDisplayed()

        // Switch to Nâng Chỉ Số tab
        composeTestRule.onNodeWithTag("tab_upgrade").performClick()
        pumpUi()
        composeTestRule.onNodeWithTag("khi_van_balance").assertIsDisplayed()

        // Switch to Túi Đồ & Trang Bị tab
        composeTestRule.onNodeWithTag("tab_inventory").performClick()
        pumpUi()
        composeTestRule.onNodeWithText("TÚI ĐỒ & VẬT PHẨM", substring = true).assertIsDisplayed()

        // Switch to Kỹ Năng (Học Skill) tab
        composeTestRule.onNodeWithTag("tab_skills").performClick()
        pumpUi()
        composeTestRule.onNodeWithText("Bí Kíp Môn Phái", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("close_profile_button").performClick()
        pumpUi(20)

        // Sound toggle & collapsible top bar toggle
        composeTestRule.onNodeWithTag("hud_sound_toggle").assertIsDisplayed().performClick()
        pumpUi()
        composeTestRule.onNodeWithTag("hud_menu_toggle").assertIsDisplayed().performClick()
        pumpUi(10)
        composeTestRule.onNodeWithTag("hud_menu_toggle").performClick()
        pumpUi(10)

        // Switch map: Tiên Gia -> Núi Phong Châu -> Quỷ Vực
        composeTestRule.onNodeWithTag("map_switch_button").performClick()
        pumpUi()
        composeTestRule.onNodeWithText("Đã dịch chuyển đến Núi Phong Châu").assertIsDisplayed()

        composeTestRule.onNodeWithTag("map_switch_button").performClick()
        pumpUi()
        composeTestRule.onNodeWithText("Đã dịch chuyển đến Quỷ Vực").assertIsDisplayed()
    }
}
