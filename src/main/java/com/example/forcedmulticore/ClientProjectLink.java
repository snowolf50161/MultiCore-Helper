package com.example.forcedmulticore;

import java.awt.Desktop;
import java.awt.Rectangle;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.GuiScreenEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** Loaded only on the physical client; uses the already bundled local logo. */
@SideOnly(Side.CLIENT)
public final class ClientProjectLink {
    private static final String URL = "https://www.curseforge.com/minecraft/mc-mods/multicore-helper";
    private static final ResourceLocation ICON = new ResourceLocation("forcedmulticore", "textures/gui/project.png");

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onMenuInit(GuiScreenEvent.InitGuiEvent.Post event) {
        GuiScreen screen = event.gui;
        if (!(screen instanceof GuiMainMenu)) return;
        current = null;
        currentScreen = null;
        List<Rectangle> occupied = new ArrayList<>();
        for (Object child : event.buttonList) {
            if (child instanceof ProjectButton) return;
            if (child instanceof GuiButton) {
                GuiButton b = (GuiButton) child;
                if (b.visible) occupied.add(new Rectangle(b.xPosition, b.yPosition, b.width, b.height));
            }
        }
        Rectangle spot = MenuLinkLayout.find(screen.width, screen.height, occupied);
        if (spot != null) event.buttonList.add(new ProjectButton(spot));
    }

    @SubscribeEvent
    public void onAction(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        final GuiScreen parent = event.gui;
        if (!(parent instanceof GuiMainMenu) || !(event.button instanceof ProjectButton)) return;
        event.setCanceled(true);
        final Minecraft mc = Minecraft.getMinecraft();
        // Never honor chat-link bypass settings: every click needs confirmation.
        mc.displayGuiScreen(new GuiConfirmOpenLink(new GuiYesNoCallback() {
            @Override
            public void confirmClicked(boolean accepted, int id) {
                if (accepted) {
                    try { Desktop.getDesktop().browse(URI.create(URL)); }
                    catch (Exception ex) { MultiCoreHelperLegacy.LOGGER.warn("Could not open project page", ex); }
                }
                mc.displayGuiScreen(parent);
            }
        }, URL, 0, false));
    }

    @SubscribeEvent
    public void onDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
        GuiScreen screen = event.gui;
        if (!(screen instanceof GuiMainMenu)) return;
        // Retain only our current button, not a stale screen or global layout.
        ProjectButton button = current;
        if (button != null && screen == currentScreen && button.visible
                && event.mouseX >= button.xPosition && event.mouseX < button.xPosition + 20
                && event.mouseY >= button.yPosition && event.mouseY < button.yPosition + 20) {
            new TooltipScreen(screen).show(I18n.format("menu.forcedmulticore.project"),
                    event.mouseX, event.mouseY);
        }
    }

    private static ProjectButton current;
    private static GuiScreen currentScreen;

    private static final class TooltipScreen extends GuiScreen {
        TooltipScreen(GuiScreen parent) {
            this.width = parent.width;
            this.height = parent.height;
            this.fontRendererObj = Minecraft.getMinecraft().fontRenderer;
        }
        void show(String text, int x, int y) {
            drawHoveringText(java.util.Collections.singletonList(text), x, y, fontRendererObj);
        }
    }

    private static final class ProjectButton extends GuiButton {
        ProjectButton(Rectangle r) { super(0x4d4348, r.x, r.y, 20, 20, ""); }
        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!visible) return;
            current = this;
            currentScreen = mc.currentScreen;
            int x = xPosition, y = yPosition;
            boolean hover = mouseX >= x && mouseX < x + 20 && mouseY >= y && mouseY < y + 20;
            drawRect(x, y, x + 20, y + 20, hover ? 0xFFFFFFFF : 0xFF808080);
            drawRect(x + 1, y + 1, x + 19, y + 19, 0xB0202020);
            mc.getTextureManager().bindTexture(ICON);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glEnable(GL11.GL_BLEND);
            // Scale the entire bundled image through normalized UVs.
            GL11.glPushMatrix();
            GL11.glTranslatef(x + 2, y + 2, 0);
            GL11.glScalef(16F / 256F, 16F / 256F, 1);
            drawTexturedModalRect(0, 0, 0, 0, 256, 256);
            GL11.glPopMatrix();
        }
    }
}

