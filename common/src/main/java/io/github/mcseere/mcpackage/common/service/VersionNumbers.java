package io.github.mcseere.mcpackage.common.service;

import io.github.mcengine.mclibs.common.version.VersionComparator;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Compares the version a jar declares with the tag a platform gives it, which
 * often differ in words: {@code 1.2-SNAPSHOT} and {@code release-1.2}.
 */
final class VersionNumbers {

    /**
     * The first dotted number of a version.
     */
    private static final Pattern NUMBER = Pattern.compile("\\d+(?:\\.\\d+)*");

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private VersionNumbers() {
    }

    /**
     * Tells whether two versions have the same number.
     *
     * @param a One version.
     * @param b The other.
     * @return True when the numbers, or two texts without one, are equal.
     */
    static boolean same(String a, String b) {
        return VersionComparator.same(number(a), number(b));
    }

    /**
     * Tells whether the platform's latest version replaces the recorded one.
     *
     * <p>Two versions that start with a number are compared. Between two tags
     * that do not, the platform's order decides, so any other tag is newer. When only
     * one does, the record was read from a jar and not from a tag, and only a higher
     * number counts: a different spelling must not bring an older release back.</p>
     *
     * @param latest   The platform's latest version.
     * @param recorded The recorded version, a different one.
     * @return True when it should be offered.
     */
    static boolean isNewer(String latest, String recorded) {
        boolean numbered = startsWithNumber(latest);
        if (numbered != startsWithNumber(recorded)) {
            return VersionComparator.isNewer(number(latest), number(recorded));
        }
        return !numbered || VersionComparator.isNewer(latest, recorded);
    }

    private static boolean startsWithNumber(String version) {
        return version.matches("(?i)v?\\d.*");
    }

    private static String number(String version) {
        Matcher found = NUMBER.matcher(version);
        return found.find() ? found.group() : version;
    }
}
