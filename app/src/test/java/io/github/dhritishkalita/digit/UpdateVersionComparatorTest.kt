package io.github.dhritishkalita.digit

import io.github.dhritishkalita.digit.updater.UpdateVersionComparator
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UpdateVersionComparatorTest {
    @Test fun detectsNewerVersions() {
        assertTrue(UpdateVersionComparator.isNewer("v1.0.1", "1.0.0"))
        assertTrue(UpdateVersionComparator.isNewer("v1.1.0", "1.0.9"))
        assertTrue(UpdateVersionComparator.isNewer("release-2.0", "1.99.9"))
    }

    @Test fun equalAndOlderAreNotUpdates() {
        assertFalse(UpdateVersionComparator.isNewer("v1.0.0", "1.0.0"))
        assertFalse(UpdateVersionComparator.isNewer("1.0", "1.0.0"))
        assertFalse(UpdateVersionComparator.isNewer("v0.9.9", "1.0.0"))
        assertFalse(UpdateVersionComparator.isNewer("", "1.0.0"))
    }

    @Test fun validatesRepoSlugsStrict() {
        assertTrue(UpdateVersionComparator.isValidRepoSlug("dhritishkalita9-arch/digit"))
        assertFalse(UpdateVersionComparator.isValidRepoSlug("../evil/repo"))
        assertFalse(UpdateVersionComparator.isValidRepoSlug("user/repo?x=1"))
        assertFalse(UpdateVersionComparator.isValidRepoSlug("not-a-slug"))
    }

    @Test fun enforcesHttpsGitHubHosts() {
        assertTrue(UpdateVersionComparator.isAllowedDownloadUrl("https://github.com/dhritishkalita9-arch/digit/releases/download/v1.0.0/digit.apk"))
        assertTrue(UpdateVersionComparator.isAllowedDownloadUrl("https://objects.githubusercontent.com/abc"))
        assertFalse(UpdateVersionComparator.isAllowedDownloadUrl("http://github.com/user/repo/file.apk"))
        assertFalse(UpdateVersionComparator.isAllowedDownloadUrl("https://github.com.evil.test/file.apk"))
    }

    @Test fun normalizesFullGitHubUrls() {
        assertTrue(UpdateVersionComparator.isValidRepoSlug("dhritishkalita9-arch/Digit."))
        assertTrue(UpdateVersionComparator.isValidRepoSlug("https://github.com/dhritishkalita9-arch/Digit."))
        assertTrue(UpdateVersionComparator.isValidRepoSlug("https://github.com/dhritishkalita9-arch/digit"))
        assertTrue(UpdateVersionComparator.isValidRepoSlug("https://github.com/dhritishkalita9-arch/digit.git"))
        org.junit.jupiter.api.Assertions.assertEquals(
            "dhritishkalita9-arch/digit",
            UpdateVersionComparator.normalizeRepoSlug("https://github.com/dhritishkalita9-arch/digit.git/")
        )
    }
}
