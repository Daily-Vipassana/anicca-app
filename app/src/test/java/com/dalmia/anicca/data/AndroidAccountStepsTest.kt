package com.dalmia.anicca.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.reminders.NotificationAskOnce
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.io.File
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class AndroidAccountStepsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val db =
        Room
            .inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    @After
    fun tearDown() = db.close()

    @Test
    fun `wiping the phone removes the paused sitting, settings, saved answers and cached pictures`() =
        runTest {
            val settings =
                PreferenceDataStoreFactory.create(
                    scope = backgroundScope,
                ) { File(folder.root, "s.preferences_pb") }
            val paused = RoomPausedSittingRepository(db.pausedSittingDao())
            paused.save(
                PausedSitting(
                    startedAt = Instant.parse("2026-12-14T06:00:00Z"),
                    startWithAnapana = true,
                    timeSatSeconds = 60,
                    sectionIndex = 0,
                    sectionElapsedSeconds = 60,
                ),
            )
            settings.edit { it[booleanPreferencesKey("anything")] = true }
            val asked = context.getSharedPreferences(NotificationAskOnce.PREFS, Context.MODE_PRIVATE)
            asked.edit().putBoolean("asked", true).commit()
            File(context.cacheDir, "photo.jpg").writeText("photo")

            wipePhone(context, db, settings)

            assertThat(paused.paused().first()).isNull()
            assertThat(settings.data.first().asMap()).isEmpty()
            assertThat(asked.all).isEmpty()
            assertThat(File(context.cacheDir, "photo.jpg").exists()).isFalse()
        }

    @Test
    fun `wiping the phone keeps the sittings another account keeps only on the phone`() =
        runTest {
            val settings =
                PreferenceDataStoreFactory.create(
                    scope = backgroundScope,
                ) { File(folder.root, "s.preferences_pb") }
            val phone = RoomSittingDocs(db.sittingDao())
            val other = SittingDoc("o", 1L, 3_600L, SOURCE_MANUAL, null, 1L, 1L)
            phone.put("other-account", other)

            wipePhone(context, db, settings)

            assertThat(phone.fetchAll("other-account")).containsExactly(other)
        }

    @Test
    fun `a network with internet counts as online`() {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val internet = ShadowNetworkCapabilities.newInstance()
        shadowOf(internet).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(connectivity).setNetworkCapabilities(connectivity.activeNetwork, internet)

        assertThat(hasInternet(context)).isTrue()
    }

    @Test
    fun `no network counts as offline`() {
        shadowOf(context.getSystemService(ConnectivityManager::class.java)).clearAllNetworks()

        assertThat(hasInternet(context)).isFalse()
    }
}
