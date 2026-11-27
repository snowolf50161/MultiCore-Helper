package com.example.forcedmulticore;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import java.net.URI;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Client entrypoint only; the image is bundled locally and links always require confirmation. */
@Environment(EnvType.CLIENT)
public final class ClientProjectLink {
    private static final String URL = "https://www.curseforge.com/minecraft/mc-mods/multicore-helper";
    private static final Identifier ICON = Identifier.fromNamespaceAndPath(
            MultiCoreHelperFabric.MOD_ID, "textures/gui/project.png");

    private ClientProjectLink() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof TitleScreen title)) return;
            var widgets = Screens.getWidgets(screen);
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

    private static final class ProjectButton extends AbstractButton {
        private final TitleScreen parent;

        private ProjectButton(TitleScreen parent, Rectangle spot) {
            super(spot.x, spot.y, spot.width, spot.height,
                    Component.translatable("menu.forcedmulticore.project"));
            this.parent = parent;
            setTooltip(Tooltip.create(getMessage()));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            // This helper always shows the vanilla warning, independent of chat-link preferences.
            ConfirmLinkScreen.confirmLinkNow(parent, URI.create(URL), false);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            graphics.fill(getX(), getY(), getX() + width, getY() + height, 0xB0202020);
            graphics.outline(getX(), getY(), width, height, isHoveredOrFocused() ? 0xFFFFFFFF : 0xFF808080);
            graphics.blit(RenderPipelines.GUI_TEXTURED, ICON, getX() + 2, getY() + 2, 0.0F, 0.0F, 16, 16, 512, 512, 512, 512);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
