package com.example.appshare

import com.example.appshare.data.AppCategory
import com.example.appshare.data.AppInfo
import com.example.appshare.data.SortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AppShareTest {

    @Test
    fun testAppCategoryValues() {
        assertEquals("All Apps", AppCategory.ALL.label)
        assertEquals("User Apps", AppCategory.USER.label)
        assertEquals("System Apps", AppCategory.SYSTEM.label)
        assertEquals("Games", AppCategory.GAMES.label)
    }

    @Test
    fun testSortOptionLabels() {
        assertEquals("Name (A - Z)", SortOption.NAME_ASC.label)
        assertEquals("Size (Largest first)", SortOption.SIZE_DESC.label)
    }

    @Test
    fun testAppInfoDataModel() {
        val app = AppInfo(
            appName = "Test App",
            packageName = "com.example.test",
            versionName = "1.0.0",
            versionCode = 1,
            apkPath = "/data/app/test.apk",
            apkSize = 1048576,
            formattedSize = "1.0 MB",
            firstInstallTime = 1000L,
            formattedInstallTime = "Jan 01, 2024",
            lastUpdateTime = 2000L,
            formattedLastUpdateTime = "Jan 02, 2024",
            isSystemApp = false,
            category = AppCategory.USER,
            categoryDisplayName = "User Apps",
            targetSdkVersion = 34,
            minSdkVersion = 24
        )

        assertEquals("Test App", app.appName)
        assertEquals("com.example.test", app.packageName)
        assertFalse(app.isSystemApp)
        assertEquals(1048576L, app.apkSize)
    }
}
