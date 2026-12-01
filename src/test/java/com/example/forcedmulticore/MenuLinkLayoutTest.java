package com.example.forcedmulticore;

import java.awt.Rectangle;
import java.util.Arrays;
import java.util.Collections;

/** Dependency-free Java 8 behavioral test, run with -ea. */
public final class MenuLinkLayoutTest {
    public static void main(String[] args) {
        Rectangle spot = MenuLinkLayout.find(427, 240, Arrays.asList(
                new Rectangle(114, 108, 200, 20), new Rectangle(114, 132, 200, 20),
                new Rectangle(114, 156, 200, 20), new Rectangle(114, 192, 200, 20)));
        assert spot != null && spot.equals(new Rectangle(318, 192, 20, 20)) : spot;
        assert MenuLinkLayout.find(320, 240, Arrays.asList(new Rectangle(4, 192, 312, 20))) == null
                : "Never float above a full bottom row";
        assert MenuLinkLayout.find(10, 10, Collections.<Rectangle>emptyList()) == null;
        for (int width : new int[]{320, 427, 640, 854}) {
            Rectangle r = MenuLinkLayout.find(width, 240,
                    Arrays.asList(new Rectangle(width / 2 - 100, 100, 200, 98)));
            assert r != null && r.x >= 4 && r.x + r.width <= width - 4 : r;
            assert !r.intersects(new Rectangle(0, 188, Math.min(160, width), 52)) : r;
        }
        System.out.println("PASS: same row, exact 4px gap, 20px size, crowded omission, tiny/scaled bounds");
    }
}

