package com.example.forcedmulticore;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.MainMenuScreen;
import net.minecraft.client.gui.screen.ConfirmOpenLinkScreen;
import net.minecraft.client.gui.widget.Widget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ForcedMultiCoreMod.MOD_ID, value = Dist.CLIENT)
public final class ClientProjectLink {
    private static final String URL = "https://www.curseforge.com/minecraft/mc-mods/multicore-helper";
    private static final ResourceLocation ICON = new ResourceLocation("forcedmulticore", "textures/gui/project.png");

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMenuInit(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!(event.getGui() instanceof MainMenuScreen)) return;
        MainMenuScreen parent = (MainMenuScreen) event.getGui();
        List<Rectangle> occupied = new ArrayList<>();
        for (Widget b : event.getWidgetList()) {
            if (b instanceof ProjectButton) return;
            if (b.visible) occupied.add(new Rectangle(b.x, b.y, b.getWidth(), b.getHeight()));
        }
        Rectangle spot = MenuLinkLayout.find(parent.width, parent.height, occupied);
        if (spot != null) event.addWidget(new ProjectButton(parent, spot));
    }

    private static final class ProjectButton extends Button {
        private final MainMenuScreen parent;
        ProjectButton(MainMenuScreen parent, Rectangle r) {
            super(r.x, r.y, 20, 20, new TranslationTextComponent("menu.forcedmulticore.project"),
                    button -> {
                        Minecraft mc = Minecraft.getInstance();
                        mc.displayGuiScreen(new ConfirmOpenLinkScreen(accepted -> {
                            if (accepted) Util.getOSType().openURI(URL);
                            mc.displayGuiScreen(parent);
                        }, URL, false));
                    });
            this.parent = parent;
        }

        @Override
        public void renderWidget(MatrixStack matrices, int mouseX, int mouseY, float partialTick) {
            fill(matrices, x, y, x + 20, y + 20, isHovered() ? 0xFFFFFFFF : 0xFF808080);
            fill(matrices, x + 1, y + 1, x + 19, y + 19, 0xB0202020);
            Minecraft.getInstance().getTextureManager().bindTexture(ICON);
            RenderSystem.color4f(1, 1, 1, 1);
            RenderSystem.enableBlend();
            matrices.push();
            matrices.translate(x + 2, y + 2, 0);
            matrices.scale(16F / 256F, 16F / 256F, 1);
            blit(matrices, 0, 0, 0F, 0F, 256, 256, 256, 256);
            matrices.pop();
            if (isHovered()) parent.renderTooltip(matrices, getMessage(), mouseX, mouseY);
        }
    }
}

