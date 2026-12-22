package com.example.inkstudio

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.inkstudio.data.GuidePrefs
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** First-run guide is shown once and stays done across reads. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GuidePrefsTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun clearPrefs() {
        app.getSharedPreferences("ink-prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun freshPrefsAreNotDone() {
        clearPrefs()
        assertFalse(GuidePrefs.isDone(app))
    }

    @Test
    fun markDoneMakesItTrueForThisAndAnotherContextRead() {
        clearPrefs()
        GuidePrefs.markDone(app)
        assertTrue(GuidePrefs.isDone(app))
        assertTrue(GuidePrefs.isDone(app.applicationContext))
    }

    @Test
    fun markDoneTwiceStaysDone() {
        clearPrefs()
        GuidePrefs.markDone(app)
        GuidePrefs.markDone(app)
        assertTrue(GuidePrefs.isDone(app))
    }

    @Test
    fun oldV1KeyDoesNotHideTheRebuiltCoach() {
        clearPrefs()
        // A user who finished the old guide keeps that old key; Stage 11 bumped to v2.
        app.getSharedPreferences("ink-prefs", Context.MODE_PRIVATE).edit().putBoolean("mobile_guide_v1", true).commit()
        assertFalse(GuidePrefs.isDone(app))
    }

    @Test
    fun resetMakesItUndoneAgain() {
        clearPrefs()
        GuidePrefs.markDone(app)
        assertTrue(GuidePrefs.isDone(app))
        GuidePrefs.reset(app)
        assertFalse(GuidePrefs.isDone(app))
    }
}
