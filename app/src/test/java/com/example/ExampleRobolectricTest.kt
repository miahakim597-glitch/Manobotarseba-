package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "xxxhdpi")
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("মানবতার সেবায়", appName)
    }

    @Test
    fun `org_logo decodes compactly at xxxhdpi without exceeding canvas limits`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.org_logo)
        assertNotNull(bitmap)
        // Ensure nodpi avoids 4x upscaling (>100 MB canvas crash on high-DPI phones)
        assertTrue("Expected <= 1024px, got ${bitmap.width}", bitmap.width <= 1024)
        assertTrue("Expected <= 1024px, got ${bitmap.height}", bitmap.height <= 1024)
        assertTrue("Decoded allocation too large: ${bitmap.allocationByteCount}", bitmap.allocationByteCount < 8 * 1024 * 1024)
    }

    @Test
    fun `MainActivity launches cleanly without crash`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:1056378265015:android:8c5d439c38f764a92bdc32")
                    .setApiKey("AIzaSyTestPlaceholderKeyForUnitTestingOnly")
                    .setProjectId("manobotarseba-69e6e")
                    .build()
            )
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(controller.get())
    }
}
