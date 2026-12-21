/*
 * Copyright (c) 2026 Blitical
 * Licensed under the MIT License
 *
 * This file is part of PrivateMOTD:
 * https://github.com/Blitical/private-motd
 *
 * License details can be found at:
 * https://github.com/Blitical/private-motd/blob/HEAD/LICENSE
 */

package dev.blitical.privateMOTD.core;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public final class MinecraftVersion implements Comparable<MinecraftVersion> {

    private final int major;
    private final int minor;
    private final int patch;

    public MinecraftVersion(int major, int minor, int patch) {
        this.major = major;
        this.minor = minor;
        this.patch = patch;
    }

    /**
     * Parses the leading numeric part of strings such as {@code 1.8.8-R0.1-SNAPSHOT} or {@code 26.3.build.12}.
     */
    public static @NotNull MinecraftVersion parse(@NotNull String version) {
        Objects.requireNonNull(version, "version");

        int[] components = new int[3];
        int componentIndex = 0;
        int index = 0;
        while (componentIndex < components.length && index < version.length()) {
            int start = index;
            while (index < version.length() && Character.isDigit(version.charAt(index))) {
                index++;
            }
            if (start == index) {
                break;
            }

            components[componentIndex++] = Integer.parseInt(version.substring(start, index));
            if (index >= version.length() || version.charAt(index) != '.') {
                break;
            }
            index++;
        }

        if (componentIndex == 0) {
            throw new IllegalArgumentException("Not a Minecraft version: " + version);
        }
        return new MinecraftVersion(components[0], components[1], components[2]);
    }

    public boolean isAtLeast(int major, int minor, int patch) {
        return compareTo(new MinecraftVersion(major, minor, patch)) >= 0;
    }

    @Override
    public int compareTo(@NotNull MinecraftVersion other) {
        if (major != other.major) {
            return Integer.compare(major, other.major);
        }
        if (minor != other.minor) {
            return Integer.compare(minor, other.minor);
        }
        return Integer.compare(patch, other.patch);
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof MinecraftVersion)) {
            return false;
        }
        return compareTo((MinecraftVersion) other) == 0;
    }

    @Override
    public int hashCode() {
        return (major * 31 + minor) * 31 + patch;
    }

    @Override
    public @NotNull String toString() {
        return patch == 0 ? major + "." + minor : major + "." + minor + "." + patch;
    }
}
