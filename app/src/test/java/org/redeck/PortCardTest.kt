package org.redeck

import org.junit.Assert.*
import org.junit.Test

class PortCardTest {
    @Test fun installedBuildNeverUsesUpdateTimestamp() {
        val app = Installed("example.port", "Example", true, 0, updatedAt = 1797720000000)
        assertEquals("Not reported", app.buildLabel())
        assertEquals("2.4-android-5 (2405)", app.copy(versionName = "2.4-android-5", versionCode = 2405).buildLabel())
        assertEquals("Build 7", app.copy(versionCode = 7).buildLabel())
    }

    @Test fun linksAreHttpsAndHaveAHostWithoutCredentials() {
        assertEquals("https://example.org/release", safeProjectLink(" https://example.org/release "))
        listOf("", "http://example.org", "file:///data/test", "https://",
            "https://name:pass@example.org", "https://example.org/white space").forEach { assertNull(it, safeProjectLink(it)) }
    }

    @Test fun referenceMatchesPackageNotLabelOrVersion() {
        assertNotNull(portReference("org.kartkrew.ringracers"))
        assertNull(portReference("Ring Racers"))
        assertNull(portReference("org.kartkrew.ringracers.fork"))
    }
}
