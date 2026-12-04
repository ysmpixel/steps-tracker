package com.manoj.steptracker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.manoj.steptracker.updater.VersionComparator;

import org.junit.Test;

public class VersionComparatorTest {

    @Test
    public void detectsNewerSemanticVersions() {
        assertTrue(VersionComparator.isNewer("v2.1.0", "2.0.0"));
        assertTrue(VersionComparator.isNewer("2.0.1", "v2.0.0"));
        assertTrue(VersionComparator.isNewer("v2.0.10", "v2.0.2"));
        assertTrue(VersionComparator.isNewer("3.0", "2.9.9"));
        assertTrue(VersionComparator.isNewer("v2.1.0", "2.1.0-beta.1"));
    }

    @Test
    public void rejectsEqualOrOlderVersions() {
        assertFalse(VersionComparator.isNewer("v2.0.0", "2.0.0"));
        assertFalse(VersionComparator.isNewer("2.0.0", "v2.0.0"));
        assertFalse(VersionComparator.isNewer("v1.9.9", "2.0.0"));
        assertFalse(VersionComparator.isNewer("2.1.0-rc1", "2.1.0"));
    }

    @Test
    public void handlesInvalidInputsSafely() {
        assertFalse(VersionComparator.isNewer("", "2.0.0"));
        assertFalse(VersionComparator.isNewer(null, "2.0.0"));
        assertFalse(VersionComparator.isNewer("release-abc", "2.0.0"));
        assertEquals("2.1.0", VersionComparator.normalize("  v2.1.0 "));
    }
}
