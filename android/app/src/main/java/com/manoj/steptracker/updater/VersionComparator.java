package com.manoj.steptracker.updater;

/**
 * Parses and compares semantic version strings (e.g. "v2.1.0", "2.0.0").
 */
public final class VersionComparator {

    private VersionComparator() {}

    /**
     * Parsed semantic version components.
     */
    static final class SemVer {
        final int major;
        final int minor;
        final int patch;
        final String preRelease;

        SemVer(int major, int minor, int patch, String preRelease) {
            this.major = major;
            this.minor = minor;
            this.patch = patch;
            this.preRelease = preRelease;
        }
    }

    /**
     * Strips leading whitespace and optional 'v'/'V' prefix.
     */
    public static String normalize(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim();
        if (trimmed.startsWith("v") || trimmed.startsWith("V")) {
            trimmed = trimmed.substring(1).trim();
        }
        return trimmed;
    }

    static SemVer parse(String raw) {
        String s = normalize(raw);
        if (s.isEmpty()) return null;

        int plusIdx = s.indexOf('+');
        if (plusIdx >= 0) {
            s = s.substring(0, plusIdx);
        }

        String preRelease = null;
        int dashIdx = s.indexOf('-');
        if (dashIdx >= 0) {
            preRelease = s.substring(dashIdx + 1).trim();
            if (preRelease.isEmpty()) preRelease = null;
            s = s.substring(0, dashIdx);
        }

        String[] parts = s.split("\\.");
        if (parts.length == 0 || parts.length > 3) return null;

        int[] nums = new int[3];
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isEmpty()) return null;
            try {
                int val = Integer.parseInt(parts[i]);
                if (val < 0) return null;
                nums[i] = val;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return new SemVer(nums[0], nums[1], nums[2], preRelease);
    }

    /**
     * Returns true if {@code candidateVersion} is strictly newer than {@code currentVersion}.
     */
    public static boolean isNewer(String candidateVersion, String currentVersion) {
        SemVer candidate = parse(candidateVersion);
        SemVer current = parse(currentVersion);
        if (candidate == null || current == null) {
            return false;
        }
        if (candidate.major != current.major) return candidate.major > current.major;
        if (candidate.minor != current.minor) return candidate.minor > current.minor;
        if (candidate.patch != current.patch) return candidate.patch > current.patch;

        // Stable release is newer than a pre-release of the same core version.
        if (current.preRelease != null && candidate.preRelease == null) return true;
        if (current.preRelease == null && candidate.preRelease != null) return false;
        if (current.preRelease != null && candidate.preRelease != null) {
            return candidate.preRelease.compareToIgnoreCase(current.preRelease) > 0;
        }
        return false;
    }
}
