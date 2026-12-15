package com.dalmia.anicca

import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = MainActivityTest.TestApp::class)
class PermissionsTest {
    @Test
    fun `the app does not ask for the advertising ID`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val asked =
            app.packageManager
                .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions
                .orEmpty()
                .toList()

        assertThat(asked).contains("android.permission.POST_NOTIFICATIONS")
        assertThat(asked).containsNoneOf(
            "com.google.android.gms.permission.AD_ID",
            "android.permission.ACCESS_ADSERVICES_AD_ID",
            "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
        )
    }
}
