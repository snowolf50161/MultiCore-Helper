package com.example.forcedmulticore;

import java.awt.Rectangle;
import java.util.List;

/** Dependency-free behavioral tests; run with Java assertions enabled. */
public final class MenuLinkLayoutTest {
    public static void main(String[] args) {
        Rectangle empty = MenuLinkLayout.find(320, 240, List.of());
        assert empty != null && empty.x >= 4 && empty.y + empty.height <= 224 : empty;
        Rectangle occupied = new Rectangle(148, 202, 24, 24);
        Rectangle moved = MenuLinkLayout.find(320, 240, List.of(occupied));
        assert moved != null && !moved.intersects(occupied) : moved;
        assert moved.y + moved.height <= 224 : "Copyright footer must remain clear";
        assert MenuLinkLayout.find(30, 40, List.of(new Rectangle(0, 0, 30, 40))) == null;
        assert MenuLinkLayout.find(10, 10, List.of()) == null;
        List<Rectangle> forgeMenu = List.of(
                new Rectangle(114, 108, 200, 20), new Rectangle(114, 132, 200, 20),
                new Rectangle(114, 156, 200, 20), new Rectangle(114, 192, 200, 20));
        Rectangle forgeSpot = MenuLinkLayout.find(427, 240, forgeMenu);
        assert forgeSpot != null && !forgeSpot.intersects(new Rectangle(0, 188, 160, 52))
                : "Do not cover Forge branding: " + forgeSpot;
        assert forgeSpot.y == 192 : "Must align with bottom button row: " + forgeSpot;
        assert forgeSpot.x == 318 : "Must leave a four-pixel gap beside row: " + forgeSpot;
        List<Rectangle> neoMenu = List.of(
                new Rectangle(168, 164, 20, 20), new Rectangle(192, 164, 20, 20),
                new Rectangle(216, 164, 20, 20), new Rectangle(240, 164, 20, 20),
                new Rectangle(114, 188, 98, 20), new Rectangle(216, 188, 98, 20));
        Rectangle neoSpot = MenuLinkLayout.find(427, 240, neoMenu);
        assert neoSpot != null && neoSpot.y == 164 && neoSpot.x == 264
                : "Prefer existing icon strip over Options/Quit row: " + neoSpot;
        for (int width : new int[]{320, 427, 640, 854}) {
            Rectangle r = MenuLinkLayout.find(width, 240, List.of(new Rectangle(width / 2 - 100, 100, 200, 98)));
            assert r != null && r.x >= 4 && r.x + r.width <= width - 4;
        }
        assert MenuLinkLayout.find(320, 240, List.of(new Rectangle(20, 192, 296, 20))) == null
                : "A full bottom row must omit the link, never float above it";
        System.out.println("PASS: empty, occupied, footer, crowded, tiny and scaled menu layouts");
    }
}
