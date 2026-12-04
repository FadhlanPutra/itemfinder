package com.lann.itemfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

import java.util.Map;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

public class HudOverlay {

    public static void register() {
        // Rendered through RenderGuiEvent.Post.
    }

    @SubscribeEvent
    public static void renderHud(RenderGuiEvent.Post event) {
        GuiGraphicsExtractor graphics = event.getGuiGraphics();
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        if (HighlightRenderer.highlightedPositions.isEmpty()) return;
        if (!HighlightRenderer.isActive()) return;

        int x = client.getWindow().getGuiScaledWidth() - 160;
        int y = 10;

        graphics.fill(x - 4, y - 2, x + 156,
            y + HighlightRenderer.highlightedPositions.size() * 11 + 14, 0xAA000000);

        String modeKey = ServerDetector.serverHasMod() ? "gui.itemfinder.mode_server" : "gui.itemfinder.mode_cache";
        Component modeComp = Component.translatable(modeKey).copy().withStyle(
            ServerDetector.serverHasMod() ? ChatFormatting.GREEN : ChatFormatting.YELLOW);
        TextDrawer.drawString(graphics,
            Component.translatable("gui.itemfinder.hud.title", modeComp), x, y, 0xFFFFFF);
        y += 11;

        BlockPos playerPos = client.player.blockPosition();
        for (Map.Entry<BlockPos, String> entry : HighlightRenderer.highlightedPositions.entrySet()) {
            BlockPos pos = entry.getKey();
            String containerId = entry.getValue();
            int dist = (int) Math.sqrt(playerPos.distSqr(pos));
            TextDrawer.drawString(graphics, ResultFormatter.hudLine(containerId, dist), x, y, 0xFFFFFF);
            y += 11;
        }
    }
}