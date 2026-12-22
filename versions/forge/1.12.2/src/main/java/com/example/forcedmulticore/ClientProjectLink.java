package com.example.forcedmulticore;

import java.awt.Desktop;
import java.awt.Rectangle;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Loaded only on the physical client; uses the already bundled local logo. */
@SideOnly(Side.CLIENT)
public final class ClientProjectLink {
    private static final String URL = "https://www.curseforge.com/minecraft/mc-mods/multicore-helper";
    private static final ResourceLocation ICON = new ResourceLocation("forcedmulticore", "textures/gui/project.png");

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onMenuInit(GuiScreenEvent.InitGuiEvent.Post event) {
        GuiScreen screen = event.getGui();
        if (!(screen instanceof GuiMainMenu)) return;
        current = null;
        currentScreen = null;
        List<Rectangle> occupied = new ArrayList<>();
        for (Object child : event.getButtonList()) {
            if (child instanceof ProjectButton) return;
            if (child instanceof GuiButton) {
                GuiButton b = (GuiButton) child;
                if (b.visible) occupied.add(new Rectangle(b.x, b.y, b.width, b.height));
            }
        }
        Rectangle spot = MenuLinkLayout.find(screen.width, screen.height, occupied);
        if (spot != null) event.getButtonList().add(new ProjectButton(spot));
    }

    @SubscribeEvent
    public void onAction(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        final GuiScreen parent = event.getGui();
        if (!(parent instanceof GuiMainMenu) || !(event.getButton() instanceof ProjectButton)) return;
        event.setCanceled(true);
        final Minecraft mc = Minecraft.getMinecraft();
        // Never honor chat-link bypass settings: every click needs confirmation.
        mc.displayGuiScreen(new GuiConfirmOpenLink(new GuiYesNoCallback() {
            @Override
            public void confirmClicked(boolean accepted, int id) {
                if (accepted) {
                    try { Desktop.getDesktop().browse(URI.create(URL)); }
                    catch (Exception ex) { MultiCoreHelper1122.LOGGER.warn("Could not open project page", ex); }
                }
                mc.displayGuiScreen(parent);
            }
        }, URL, 0, false));
    }

    @SubscribeEvent
    public void onDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
        GuiScreen screen = event.getGui();
        if (!(screen instanceof GuiMainMenu)) return;
        // Retain only our current button, not a stale screen or global layout.
        ProjectButton button = current;
        if (button != null && screen == currentScreen && button.visible
                && event.getMouseX() >= button.x && event.getMouseX() < button.x + 20
                && event.getMouseY() >= button.y && event.getMouseY() < button.y + 20) {
            net.minecraftforge.fml.client.config.GuiUtils.drawHoveringText(
                    java.util.Collections.singletonList(I18n.format("menu.forcedmulticore.project")),
                    event.getMouseX(), event.getMouseY(), screen.width, screen.height, 300,
                    Minecraft.getMinecraft().fontRenderer);
        }
    }

    private static ProjectButton current;
    private static GuiScreen currentScreen;

    private static final class ProjectButton extends GuiButton {
        ProjectButton(Rectangle r) { super(0x4d4348, r.x, r.y, 20, 20, ""); }
        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partialTicks) {
            if (!visible) return;
            current = this;
            currentScreen = mc.currentScreen;
            int x = this.x, y = this.y;
            boolean hover = mouseX >= x && mouseX < x + 20 && mouseY >= y && mouseY < y + 20;
            drawRect(x, y, x + 20, y + 20, hover ? 0xFFFFFFFF : 0xFF808080);
            drawRect(x + 1, y + 1, x + 19, y + 19, 0xB0202020);
            mc.getTextureManager().bindTexture(ICON);
            // Keep Minecraft's GL cache synchronized with the actual driver state.
            // Raw GL11 color/blend calls can corrupt the following panorama pass.
            GlStateManager.resetColor();
            GlStateManager.color(1F, 1F, 1F, 1F);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            try {
                Gui.drawScaledCustomSizeModalRect(x + 2, y + 2, 0, 0,
                        256, 256, 16, 16, 256F, 256F);
            } finally {
                GlStateManager.disableBlend();
                GlStateManager.resetColor();
                GlStateManager.color(1F, 1F, 1F, 1F);
            }
        }
    }
}

