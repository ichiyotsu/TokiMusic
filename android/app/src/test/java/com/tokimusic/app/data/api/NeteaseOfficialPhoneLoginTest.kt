package com.tokimusic.app.data.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeteaseOfficialPhoneLoginTest {
    @Test
    fun websiteLaunchUsesOnlyFixedOfficialHttpsPage() {
        val opened = mutableListOf<String>()
        assertTrue(NeteaseOfficialPhoneLogin.open { opened.add(it) })
        assertEquals(listOf("https://music.163.com/"), opened)
    }

    @Test
    fun websiteLaunchFailureIsNotReportedAsOpened() {
        assertFalse(NeteaseOfficialPhoneLogin.open { throw IllegalStateException("No browser") })
    }
}
