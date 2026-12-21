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

package dev.blitical.privateMOTD.core.config.settings.trust;

import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigNode;
import org.jetbrains.annotations.NotNull;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A single IP address or a CIDR range such as {@code 192.168.0.0/16}, for IPv4 and IPv6. Parsing never performs a
 * DNS lookup: host names are rejected.
 */
public final class AddressRange {

    private final @NotNull String text;
    private final byte @NotNull [] network;
    private final int prefixLength;

    private AddressRange(@NotNull String text, byte @NotNull [] network, int prefixLength) {
        this.text = text;
        this.network = network;
        this.prefixLength = prefixLength;
    }

    public static @NotNull AddressRange parse(@NotNull String text) {
        Objects.requireNonNull(text, "text");

        String trimmed = text.trim();
        int slash = trimmed.indexOf('/');
        byte[] network = parseAddress(slash < 0 ? trimmed : trimmed.substring(0, slash));
        int maxPrefixLength = network.length * Byte.SIZE;
        if (slash < 0) {
            return new AddressRange(trimmed, network, maxPrefixLength);
        }

        int prefixLength;
        try {
            prefixLength = Integer.parseInt(trimmed.substring(slash + 1));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException('"' + trimmed + "\" has an invalid range size after the '/'");
        }
        if (prefixLength < 0 || prefixLength > maxPrefixLength) {
            throw new IllegalArgumentException('"' + trimmed + "\" needs a range size between 0 and "
                    + maxPrefixLength);
        }
        return new AddressRange(trimmed, network, prefixLength);
    }

    /**
     * Parses a single IPv4 or IPv6 address without ever performing a DNS lookup.
     *
     * @throws IllegalArgumentException when the text is not an IP address
     */
    public static @NotNull InetAddress parseLiteral(@NotNull String text) {
        String trimmed = Objects.requireNonNull(text, "text").trim();
        try {
            return InetAddress.getByAddress(parseAddress(trimmed));
        } catch (UnknownHostException exception) {
            throw notAnAddress(trimmed);
        }
    }

    static @NotNull List<AddressRange> readAll(@NotNull ConfigNode node, @NotNull String key) throws ConfigException {
        List<String> rawRanges = node.stringList(key);
        List<AddressRange> ranges = new ArrayList<>(rawRanges.size());
        for (int index = 0; index < rawRanges.size(); index++) {
            try {
                ranges.add(parse(rawRanges.get(index)));
            } catch (IllegalArgumentException exception) {
                throw node.error(key + '[' + index + ']', exception.getMessage());
            }
        }
        return Collections.unmodifiableList(ranges);
    }

    public boolean contains(@NotNull InetAddress candidate) {
        byte[] address = candidate.getAddress();
        if (address.length != network.length) {
            return false;
        }

        int fullBytes = prefixLength / Byte.SIZE;
        for (int index = 0; index < fullBytes; index++) {
            if (address[index] != network[index]) {
                return false;
            }
        }

        int remainingBits = prefixLength % Byte.SIZE;
        if (remainingBits == 0) {
            return true;
        }
        int mask = (0xFF << (Byte.SIZE - remainingBits)) & 0xFF;
        return (address[fullBytes] & mask) == (network[fullBytes] & mask);
    }

    @Override
    public @NotNull String toString() {
        return text;
    }

    private static byte @NotNull [] parseAddress(@NotNull String text) {
        if (text.indexOf(':') >= 0) {
            return parseIpv6(text);
        }
        return parseIpv4(text);
    }

    private static byte @NotNull [] parseIpv4(@NotNull String text) {
        String[] octets = text.split("\\.", -1);
        if (octets.length != 4) {
            throw notAnAddress(text);
        }

        byte[] address = new byte[4];
        for (int index = 0; index < octets.length; index++) {
            String octet = octets[index];
            if (octet.isEmpty() || octet.length() > 3 || !isDigits(octet)) {
                throw notAnAddress(text);
            }
            int number = Integer.parseInt(octet);
            if (number > 255) {
                throw notAnAddress(text);
            }
            address[index] = (byte) number;
        }
        return address;
    }

    private static byte @NotNull [] parseIpv6(@NotNull String text) {
        // A colon makes InetAddress treat the text as an IPv6 literal, so this never reaches DNS.
        if (text.indexOf('%') >= 0) {
            throw notAnAddress(text);
        }
        try {
            return InetAddress.getByName(text).getAddress();
        } catch (UnknownHostException exception) {
            throw notAnAddress(text);
        }
    }

    private static boolean isDigits(@NotNull String text) {
        for (int index = 0; index < text.length(); index++) {
            if (!Character.isDigit(text.charAt(index))) {
                return false;
            }
        }
        return true;
    }

    private static @NotNull IllegalArgumentException notAnAddress(@NotNull String text) {
        return new IllegalArgumentException('"' + text + "\" is not an IP address");
    }
}
