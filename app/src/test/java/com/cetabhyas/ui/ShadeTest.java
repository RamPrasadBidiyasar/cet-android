package com.cetabhyas.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ShadeTest {
    @Test
    public void modeDecidesAndSystemFollowsThePhone() {
        assertTrue(Shade.dark(Shade.DARK, false));
        assertFalse(Shade.dark(Shade.LIGHT, true));
        assertTrue(Shade.dark(Shade.SYSTEM, true));
        assertFalse(Shade.dark(Shade.SYSTEM, false));
        assertFalse(Shade.dark("anything else", false));
    }

    @Test
    public void flipTurnsLightSurfacesDarkAndDarkTextLight() {
        assertTrue(Shade.lightness(Shade.flip(0xFFFFFFFF)) < .2);
        assertTrue(Shade.lightness(Shade.flip(0xFFF1ECE3)) < .25);
        assertTrue(Shade.lightness(Shade.flip(0xFF3E3A34)) > .65);
    }

    @Test
    public void flipKeepsHueAndAlpha() {
        int red = Shade.flip(0xFFB83A1E);
        assertTrue(((red >> 16) & 0xFF) > ((red >> 8) & 0xFF));
        assertTrue(((red >> 16) & 0xFF) > (red & 0xFF));
        assertEquals(0x80, Shade.flip(0x80FFFFFF) >>> 24);
    }
}
