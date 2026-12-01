package com.example.forcedmulticore;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.ConfirmLinkScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.client.gl.RenderPipelines;

/** Client entrypoint only; the image is bundled locally and links always require confirmation. */
@Environment(EnvType.CLIENT)
public final class ClientProjectLink {
    private static final String URL = "https://www.curseforge.com/minecraft/mc-mods/multicore-helper";
    private static final Identifier ICON = Identifier.of(
            MultiCoreHelperFabric.MOD_ID, "textures/gui/project.png");

    private ClientProjectLink() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof TitleScreen title)) return;
            var widgets = Screens.getButtons(screen);
            List<Rectangle> occupied = new ArrayList<>();
            for (var widget : widgets) {
                if (widget instanceof ProjectButton) return;
                if (widget.visible) {
                    occupied.add(new Rectangle(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight()));
                }
            }
            Rectangle spot = MenuLinkLayout.find(width, height, occupied);
            if (spot != null) widgets.add(new ProjectButton(title, spot));
        });
    }

    private static final class ProjectButton extends PressableWidget {
        private final TitleScreen parent;

        private ProjectButton(TitleScreen parent, Rectangle spot) {
            super(spot.x, spot.y, spot.width, spot.height,
                    Text.translatable("menu.forcedmulticore.project"));
            this.parent = parent;
            setTooltip(Tooltip.of(getMessage()));
        }

        @Override
        public void onPress() {
            // This helper always shows the vanilla warning, independent of chat-link preferences.
            ConfirmLinkScreen.open(parent, URL, false);
        }

        @Override
        protected void renderWidget(DrawContext graphics, int mouseX, int mouseY, float delta) {
            graphics.fill(getX(), getY(), getX() + width, getY() + height, 0xB0202020);
            graphics.drawBorder(getX(), getY(), width, height, isSelected() ? 0xFFFFFFFF : 0xFF808080);
            graphics.drawTexture(RenderPipelines.GUI_TEXTURED, ICON, getX() + 2, getY() + 2, 0.0F, 0.0F, 16, 16, 512, 512, 512, 512);
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder output) {
            appendDefaultNarrations(output);
        }
    }
}
