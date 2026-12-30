package com.example.forcedmulticore.mixin;

import com.example.forcedmulticore.MultiCoreHelperFabric;
import com.example.forcedmulticore.MultiCoreHelperFabricClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void forcedmulticore$appendInfo(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!MultiCoreHelperFabricClient.isF3InfoEnabled()) return;
        var font = Minecraft.getInstance().font;
        var lines = MultiCoreHelperFabric.f3Lines();
        int y = graphics.guiHeight() - lines.size() * (font.lineHeight + 2) - 4;
        for (String line : lines) {
            int x = Math.max(2, graphics.guiWidth() - font.width(line) - 4);
            graphics.fill(x - 2, y - 1, graphics.guiWidth() - 2, y + font.lineHeight + 1, 0xB0000000);
            graphics.text(font, line, x, y, 0xFFFFFFFF);
            y += font.lineHeight + 2;
        }
    }
}
