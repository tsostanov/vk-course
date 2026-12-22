package com.example.vkcourse.applist

import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.vkcourse.applist.data.local.AppDatabase
import com.example.vkcourse.applist.data.network.CatalogApi
import com.example.vkcourse.applist.di.NetworkModule
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@HiltAndroidTest
@UninstallModules(NetworkModule::class)
class ScreenshotViewerTest {
    @Inject lateinit var database: AppDatabase

    private val landscape = Color(0xFF218752)
    private val portrait = Color(0xFFC43277)

    @BindValue
    @JvmField
    val api: CatalogApi = FakeCatalogApi(
        screenshotUrlsByApp = mapOf(
            "vk" to listOf(
                imageUrl(320, 160, landscape),
                imageUrl(160, 320, portrait),
                "data:image/png;base64,AA==",
            ),
            "music" to listOf(imageUrl(320, 160, landscape)),
        ),
    )

    @get:Rule(order = 0)
    val hilt = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun prepareCatalog() {
        hilt.inject()
        runBlocking(Dispatchers.IO) { database.clearAllTables() }
        waitForTag("app_list")
    }

    @Test
    fun appWithoutScreenshotsHasNoGallery() {
        openDetails("video")
        compose.onNodeWithTag("app_details").assertIsDisplayed()
        compose.onNodeWithTag("screenshot_gallery").assertDoesNotExist()
    }

    @Test
    fun singleScreenshotDisablesBothNavigationButtons() {
        openDetails("music")
        openScreenshot(0)
        compose.onNodeWithTag("screenshot_counter").assertTextEquals("1 из 1")
        compose.onNodeWithTag("screenshot_previous").assertIsNotEnabled()
        compose.onNodeWithTag("screenshot_next").assertIsNotEnabled()
        waitForTag("screenshot_image_loaded")
        compose.onNodeWithTag("screenshot_close").performClick()
        compose.onNodeWithTag("screenshot_viewer").assertDoesNotExist()
        compose.onNodeWithTag("screenshot_thumbnail_0").assertIsDisplayed()
    }

    @Test
    fun tappedScreenshotFitsAndButtonsNavigateWithBoundaryChecks() {
        openDetails("vk")
        openScreenshot(1)
        compose.onNodeWithTag("screenshot_counter").assertTextEquals("2 из 3")
        assertFittedImage(portrait, aspectRatio = 0.5f)
        compose.onNodeWithTag("screenshot_viewer").performTouchInput { swipeLeft() }
        compose.onNodeWithTag("screenshot_counter").assertTextEquals("2 из 3")

        compose.onNodeWithTag("screenshot_previous").performClick()
        compose.onNodeWithTag("screenshot_counter").assertTextEquals("1 из 3")
        compose.onNodeWithTag("screenshot_previous").assertIsNotEnabled()
        assertFittedImage(landscape, aspectRatio = 2f)

        compose.onNodeWithTag("screenshot_next").performClick()
        compose.onNodeWithTag("screenshot_counter").assertTextEquals("2 из 3")
        assertFittedImage(portrait, aspectRatio = 0.5f)
        compose.onNodeWithTag("screenshot_next").performClick()
        compose.onNodeWithTag("screenshot_counter").assertTextEquals("3 из 3")
        compose.onNodeWithTag("screenshot_next").assertIsNotEnabled()
        pressBack()
        compose.onNodeWithTag("screenshot_viewer").assertDoesNotExist()
        compose.onNodeWithTag("screenshot_thumbnail_1").assertIsDisplayed()
        openScreenshot(0)
        compose.onNodeWithTag("screenshot_counter").assertTextEquals("1 из 3")
    }

    @Test
    fun loadFailureKeepsNavigationAndCloseAvailable() {
        openDetails("vk")
        openScreenshot(1)
        compose.onNodeWithTag("screenshot_next").performClick()
        waitForTag("screenshot_error")
        compose.onNodeWithTag("screenshot_error")
            .assertIsDisplayed()
            .assertTextEquals("Не удалось загрузить снимок.")
        compose.onNodeWithTag("screenshot_close").assertIsEnabled()
        compose.onNodeWithTag("screenshot_previous").performClick()
        assertFittedImage(portrait, aspectRatio = 0.5f)
        compose.onNodeWithTag("screenshot_next").performClick()
        waitForTag("screenshot_error")
        compose.onNodeWithTag("screenshot_close").performClick()
        compose.onNodeWithTag("screenshot_viewer").assertDoesNotExist()
        compose.onNodeWithTag("screenshot_thumbnail_1").assertIsDisplayed()
    }

    private fun openDetails(appId: String) {
        compose.onNodeWithTag("app_$appId").performClick()
        waitForTag("app_details")
    }

    private fun openScreenshot(index: Int) {
        compose.onNodeWithTag("screenshot_thumbnail_$index").performScrollTo().performClick()
    }

    private fun waitForTag(tag: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertFittedImage(expectedColor: Color, aspectRatio: Float) {
        waitForTag("screenshot_image_loaded")
        val pixels = compose.onNodeWithTag("screenshot_image_loaded").captureToImage().toPixelMap()
        val centerX = pixels.width / 2
        val centerY = pixels.height / 2
        assertEquals(expectedColor.toArgb(), pixels[centerX, centerY].toArgb())
        if (pixels.width > pixels.height * aspectRatio) {
            val imageHalfWidth = (pixels.height * aspectRatio / 2).toInt()
            assertEquals(expectedColor.toArgb(), pixels[centerX + imageHalfWidth - 6, centerY].toArgb())
            assertNotEquals(expectedColor.toArgb(), pixels[centerX + imageHalfWidth + 6, centerY].toArgb())
        } else {
            val imageHalfHeight = (pixels.width / aspectRatio / 2).toInt()
            assertEquals(expectedColor.toArgb(), pixels[centerX, centerY + imageHalfHeight - 6].toArgb())
            assertNotEquals(expectedColor.toArgb(), pixels[centerX, centerY + imageHalfHeight + 6].toArgb())
        }
    }

    private fun imageUrl(width: Int, height: Int, color: Color): String {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(color.toArgb())
        val png = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, png)
        bitmap.recycle()
        return "data:image/png;base64,${Base64.encodeToString(png.toByteArray(), Base64.NO_WRAP)}"
    }
}
