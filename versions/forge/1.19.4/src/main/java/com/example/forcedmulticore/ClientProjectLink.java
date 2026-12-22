package com.example.forcedmulticore;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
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
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MultiCoreHelperForge.MOD_ID, value = Dist.CLIENT)
public final class ClientProjectLink {
    private static final String URL = "https://www.curseforge.com/minecraft/mc-mods/multicore-helper";
    private static final ResourceLocation ICON = new ResourceLocation(MultiCoreHelperForge.MOD_ID, "textures/gui/project.png");

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMenuInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen screen)) return;
        List<Rectangle> occupied = new ArrayList<>();
        for (var child : event.getListenersList()) {
            if (child instanceof ProjectButton) return;
            if (child instanceof AbstractWidget w && w.visible) occupied.add(new Rectangle(w.getX(), w.getY(), w.getWidth(), w.getHeight()));
        }
        Rectangle spot = MenuLinkLayout.find(screen.width, screen.height, occupied);
        if (spot != null) event.addListener(new ProjectButton(screen, spot));
    }

    private static final class ProjectButton extends AbstractButton {
        private final TitleScreen parent;
        ProjectButton(TitleScreen parent, Rectangle spot) {
            super(spot.x, spot.y, 20, 20, Component.translatable("menu.forcedmulticore.project"));
            this.parent = parent;
            setTooltip(Tooltip.create(getMessage()));
        }
        @Override public void onPress() {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new ConfirmLinkScreen(confirmed -> {
                if (confirmed) Util.getPlatform().openUri(URL);
                mc.setScreen(parent);
            }, URL, false));
        }
        @Override public void renderWidget(PoseStack pose, int mouseX, int mouseY, float partial) {
            fill(pose, getX(), getY(), getX() + width, getY() + height, 0xB0202020);
            renderOutline(pose, getX(), getY(), width, height, isHoveredOrFocused() ? 0xFFFFFFFF : 0xFF808080);
            RenderSystem.setShaderTexture(0, ICON);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            blit(pose, getX() + 2, getY() + 2, 0.0F, 0.0F, 16, 16, 16, 16);
        }
        @Override protected void updateWidgetNarration(NarrationElementOutput output) { defaultButtonNarrationText(output); }
    }
}
