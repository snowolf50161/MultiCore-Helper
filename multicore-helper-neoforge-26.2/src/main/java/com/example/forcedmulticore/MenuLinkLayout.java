package com.example.forcedmulticore;

import java.awt.Rectangle;
import java.util.List;
import java.util.ArrayList;

final class MenuLinkLayout {
    static Rectangle find(int width, int height, List<Rectangle> occupied) {
        List<Rectangle> blocked = new ArrayList<>(occupied);
        // Forge draws branding outside the widget list; protect it separately.
        blocked.add(new Rectangle(0, height - 52, Math.min(160, width), 52));
        blocked.add(new Rectangle(Math.max(0, width - 260), height - 24, 260, 24));
        // Anchor to the existing 20px bottom button row, not an arbitrary
        // free grid cell above it. Never move other mods' buttons.
        int fallbackY = occupied.stream().filter(r -> r.height == 20 && r.y >= height / 2
                        && r.y + r.height <= height - 24)
                .mapToInt(r -> r.y).max().orElse(height - 48);
        // 26.2 NeoForge keeps its icon strip above the Options/Quit row.
        // Prefer that existing square-button strip when present.
        int y = occupied.stream().filter(r -> r.width == 20 && r.height == 20
                        && r.y >= height / 2 && r.y + r.height <= height - 24)
                .mapToInt(r -> r.y).max().orElse(fallbackY);
        if (y < 4 || y + 20 > height - 24) return null;
        int right = occupied.stream().filter(r -> r.y < y + 20 && r.y + r.height > y)
                .mapToInt(r -> r.x + r.width).max().orElse((width - 20) / 2 - 4);
        // Prefer exactly the same 4px spacing as the vanilla row.
        for (int x = right + 4; x + 20 <= width - 4; x += 24) {
            Rectangle candidate = new Rectangle(x, y, 20, 20);
            Rectangle padded = new Rectangle(x - 2, y - 2, 24, 24);
            if (x >= 4 && blocked.stream().noneMatch(padded::intersects)) return candidate;
        }
        // No room on this row: omit the link instead of floating it above.
        return null;
    }
}
