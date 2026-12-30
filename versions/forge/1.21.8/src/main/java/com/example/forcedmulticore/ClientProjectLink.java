package com.example.forcedmulticore;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only, local asset; never fetches remote images or opens links on load. */
@Mod.EventBusSubscriber(modid = MultiCoreHelperForge.MOD_ID, value = Dist.CLIENT)
public final class ClientProjectLink {
    private static final String URL = "https://www.curseforge.com/minecraft/mc-mods/multicore-helper";
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(
            MultiCoreHelperForge.MOD_ID, "textures/gui/project.png");

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onMenuInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen screen)) return;
        List<Rectangle> occupied = new ArrayList<>();
        for (var child : event.getListenersList()) {
            if (child instanceof ProjectButton) return; // idempotent registration
            if (child instanceof AbstractWidget widget && widget.visible) {
                occupied.add(new Rectangle(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight()));
            }
        }
        Rectangle spot = MenuLinkLayout.find(screen.width, screen.height, occupied);
        if (spot != null) event.addListener(new ProjectButton(screen, spot));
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
        public void onPress() {
            // Force vanilla confirmation regardless of the user's chat-link setting.
            ConfirmLinkScreen.confirmLinkNow(parent, URL, false);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(getX(), getY(), getX() + width, getY() + height, 0xB0202020);
            graphics.renderOutline(getX(), getY(), width, height, isHoveredOrFocused() ? 0xFFFFFFFF : 0xFF808080);
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, ICON, getX() + 2, getY() + 2, 0.0F, 0.0F, 16, 16, 16, 16);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
