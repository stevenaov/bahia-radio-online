package com.bahiaradio.online.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {

    @Test
    fun detectsNewerPatchMinorAndMajorVersions() {
        assertTrue(VersionComparator.isNewer("v1.2.1", "1.2.0"))
        assertTrue(VersionComparator.isNewer("v1.3.0", "1.2.9"))
        assertTrue(VersionComparator.isNewer("v1.5.0", "1.4.0"))
        assertTrue(VersionComparator.isNewer("v2.0.0", "1.9.9"))
        assertTrue(VersionComparator.isNewer("1.10.0", "1.2.0"))
    }

    @Test
    fun returnsFalseForSameOrOlderVersions() {
        assertFalse(VersionComparator.isNewer("v1.2.0", "1.2.0"))
        assertFalse(VersionComparator.isNewer("1.2.0", "v1.2.0"))
        assertFalse(VersionComparator.isNewer("v1.1.9", "1.2.0"))
        assertFalse(VersionComparator.isNewer("v0.9.5", "1.0.0"))
    }

    @Test
    fun sanitizesApkFileNameAgainstPathTraversal() {
        assertEquals(
            "BahiaRadioOnline-v1.5.0.apk",
            AppUpdateManager.sanitizeApkFileName("../../BahiaRadioOnline-v1.5.0.apk"),
        )
        assertEquals(
            "update_file.apk",
            AppUpdateManager.sanitizeApkFileName("update file"),
        )
        assertEquals(
            "bahia-radio-update.apk",
            AppUpdateManager.sanitizeApkFileName("   "),
        )
    }
}
