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

import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.UnknownHostException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AddressRangeTest {

    @Test
    void matchesSingleAddressesAndRanges() throws UnknownHostException {
        assertTrue(AddressRange.parse("127.0.0.1").contains(address("127.0.0.1")));
        assertFalse(AddressRange.parse("127.0.0.1").contains(address("127.0.0.2")));

        AddressRange lan = AddressRange.parse("192.168.0.0/16");
        assertTrue(lan.contains(address("192.168.255.7")));
        assertFalse(lan.contains(address("192.169.0.1")));

        AddressRange oddPrefix = AddressRange.parse("10.0.0.0/9");
        assertTrue(oddPrefix.contains(address("10.127.255.255")));
        assertFalse(oddPrefix.contains(address("10.128.0.0")));

        assertTrue(AddressRange.parse("0.0.0.0/0").contains(address("8.8.8.8")));
    }

    @Test
    void matchesIpv6WithoutMixingFamilies() throws UnknownHostException {
        AddressRange range = AddressRange.parse("2001:db8::/32");
        assertTrue(range.contains(address("2001:db8:1::5")));
        assertFalse(range.contains(address("2001:db9::1")));
        assertFalse(range.contains(address("32.1.13.184")));
    }

    @Test
    void rejectsAnythingThatIsNotAnIpLiteral() {
        assertThrows(IllegalArgumentException.class, () -> AddressRange.parse("localhost"));
        assertThrows(IllegalArgumentException.class, () -> AddressRange.parse("example.com"));
        assertThrows(IllegalArgumentException.class, () -> AddressRange.parse("999.1.1.1"));
        assertThrows(IllegalArgumentException.class, () -> AddressRange.parse("1.2.3"));
        assertThrows(IllegalArgumentException.class, () -> AddressRange.parse("10.0.0.0/33"));
        assertThrows(IllegalArgumentException.class, () -> AddressRange.parse("10.0.0.0/abc"));
    }

    private static InetAddress address(String literal) throws UnknownHostException {
        return InetAddress.getByName(literal);
    }
}
