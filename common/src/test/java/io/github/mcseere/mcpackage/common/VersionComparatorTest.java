package io.github.mcseere.mcpackage.common;

import io.github.mcseere.mcpackage.common.version.VersionComparator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VersionComparatorTest {

    @Test
    void ordersVersionNumbers() {
        assertTrue(VersionComparator.isNewer("1.10.0", "1.9.9"));
        assertTrue(VersionComparator.isNewer("v2.0", "1.99"));
        assertTrue(VersionComparator.isNewer("1.2.1", "1.2"));
        assertTrue(VersionComparator.isNewer("1.2", "1.2-beta"));
        assertTrue(VersionComparator.isNewer("1.2-rc2", "1.2-rc1"));
        assertFalse(VersionComparator.isNewer("1.2.0", "1.2"));
        assertTrue(VersionComparator.same("v1.2.0", "1.2"));
        assertFalse(VersionComparator.isNewer("1.0.0-SNAPSHOT", "1.0.0"));
    }
}
