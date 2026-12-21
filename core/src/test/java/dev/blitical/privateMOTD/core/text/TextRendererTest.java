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

package dev.blitical.privateMOTD.core.text;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextRendererTest {

    private final TextRenderer legacyOnly = new TextRenderer(false);
    private final TextRenderer withHex = new TextRenderer(true);

    @Test
    void translatesLegacyCodes() {
        assertEquals("§aGreen", legacyOnly.legacy("&aGreen"));
        assertEquals("§aGreen", legacyOnly.legacy("§aGreen"));
        assertEquals("§c§lBold red", legacyOnly.legacy("&c&lBold red"));
    }

    @Test
    void colorCodesResetFormattingLikeLegacyText() {
        assertEquals("§c§lA§9B", legacyOnly.legacy("&c&lA&9B"));
    }

    @Test
    void leavesAmpersandsThatAreNotCodesAlone() {
        assertEquals("Tom & Jerry &z", legacyOnly.legacy("Tom & Jerry &z"));
    }

    @Test
    void mixesMiniMessageWithLegacyCodes() {
        assertEquals("§a§lHi", legacyOnly.legacy("&a<bold>Hi"));
    }

    @Test
    void writesHexOnlyWhenTheServerSupportsIt() {
        assertEquals("§x§f§f§0§0§0§0Red", withHex.legacy("&#ff0000Red"));
        assertEquals("§x§f§f§0§0§0§0Red", withHex.legacy("&x&f&f&0&0&0&0Red"));
        assertEquals("§aGreen", legacyOnly.legacy("&#55ff55Green"));
    }
}
