package io.github.mcseere.mcpackage.common.version;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Orders the loosely semantic version strings plugin platforms publish.
 *
 * <p>A leading {@code v} is ignored, the rest is split on {@code . - _ +} and
 * spaces, and the parts are compared in turn: numbers numerically, words
 * alphabetically, and a number above a word. When one version runs out of parts
 * first, the missing parts read as zero beside a number ({@code 1.2.0 = 1.2},
 * {@code 1.2.1 > 1.2}) and as a release beside a word, which makes the
 * pre-release older ({@code 1.2-beta < 1.2}).</p>
 */
public final class VersionComparator implements Comparator<String> {

    /**
     * The shared instance.
     */
    public static final VersionComparator INSTANCE = new VersionComparator();

    /**
     * Builds the comparator; use {@link #INSTANCE}.
     */
    private VersionComparator() {
    }

    /**
     * Reports whether a candidate version is newer than an installed one.
     *
     * @param candidate The version offered.
     * @param installed The version installed.
     * @return True when the candidate orders after the installed version.
     */
    public static boolean isNewer(String candidate, String installed) {
        return INSTANCE.compare(candidate, installed) > 0;
    }

    /**
     * Reports whether two version strings name the same version.
     *
     * @param a One version.
     * @param b The other.
     * @return True when they compare equal.
     */
    public static boolean same(String a, String b) {
        return INSTANCE.compare(a, b) == 0;
    }

    @Override
    public int compare(String a, String b) {
        List<String> left = parts(a);
        List<String> right = parts(b);
        int longest = Math.max(left.size(), right.size());
        for (int i = 0; i < longest; i++) {
            String x = (i < left.size()) ? left.get(i) : null;
            String y = (i < right.size()) ? right.get(i) : null;
            int result;
            if (x == null) {
                // A missing part reads as zero beside a number, and as the
                // release beside a word such as "beta", which it outranks.
                result = isNumber(y) ? comparePart("0", y) : 1;
            } else if (y == null) {
                result = isNumber(x) ? comparePart(x, "0") : -1;
            } else {
                result = comparePart(x, y);
            }
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    /**
     * Compares one part of each version.
     *
     * @param a One part.
     * @param b The other.
     * @return The ordering.
     */
    private static int comparePart(String a, String b) {
        boolean numberA = isNumber(a);
        boolean numberB = isNumber(b);
        if (numberA && numberB) {
            String x = a.replaceFirst("^0+(?=.)", "");
            String y = b.replaceFirst("^0+(?=.)", "");
            return (x.length() != y.length()) ? Integer.compare(x.length(), y.length()) : x.compareTo(y);
        }
        if (numberA != numberB) {
            return numberA ? 1 : -1;
        }
        return a.compareTo(b);
    }

    /**
     * Splits a version into its comparable parts.
     *
     * @param version The version; may be null.
     * @return The lowercase parts.
     */
    private static List<String> parts(String version) {
        String v = (version == null) ? "" : version.strip().toLowerCase(Locale.ROOT);
        if (v.startsWith("v") && v.length() > 1 && Character.isDigit(v.charAt(1))) {
            v = v.substring(1);
        }
        List<String> parts = new ArrayList<>();
        for (String token : v.split("[.\\-_+\\s]+")) {
            // Split runs such as "1rc2" into "1", "rc", "2".
            for (String piece : token.split("(?<=\\d)(?=\\D)|(?<=\\D)(?=\\d)")) {
                if (!piece.isEmpty()) {
                    parts.add(piece);
                }
            }
        }
        return parts;
    }

    /**
     * Reports whether a part is all digits.
     *
     * @param part The part.
     * @return True for a number.
     */
    private static boolean isNumber(String part) {
        return !part.isEmpty() && part.chars().allMatch(Character::isDigit);
    }
}
