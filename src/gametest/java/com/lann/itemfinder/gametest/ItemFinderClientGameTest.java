package com.lann.itemfinder.gametest;


import com.lann.itemfinder.HighlightRenderer;
import com.lann.itemfinder.ModConfigScreen;
import com.lann.itemfinder.SearchScreen;
import com.lann.itemfinder.StorageScanner;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;

import java.util.List;

@SuppressWarnings("UnstableApiUsage")
public class ItemFinderClientGameTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {

            for (int i = 0; i < 40; i++) {
                context.waitTick();
            }

            context.takeScreenshot("01-world-baseline");

            for (int i = 0; i < 20; i++) {
                context.waitTick();
            }

            context.takeScreenshot("02-hud-after-mod-loaded");

            // Exercise the 26.4 submit-based highlight path (LevelRenderEvents.COLLECT_SUBMITS /
            // LevelSubmitContext) and the HUD text path while a highlight is active.
            context.runOnClient(client -> {
                BlockPos pos = client.player.blockPosition().offset(2, 0, 0);
                HighlightRenderer.setHighlights(List.of(
                    new StorageScanner.SearchResult(pos, "minecraft:chest", 1)
                ));
            });

            for (int i = 0; i < 10; i++) {
                context.waitTick();
            }

            context.takeScreenshot("03-highlight-and-hud");

            context.runOnClient(client -> HighlightRenderer.clearHighlights());

            // Exercise Screen.extractRenderState(GuiGraphicsExtractor) in its 26.4
            // single-argument form on both mod screens (incl. mouseX()/mouseY()).
            context.setScreen(SearchScreen::new);
            context.waitForScreen(SearchScreen.class);

            for (int i = 0; i < 10; i++) {
                context.waitTick();
            }

            context.takeScreenshot("04-search-screen");

            context.setScreen(() -> new ModConfigScreen(null));
            context.waitForScreen(ModConfigScreen.class);

            for (int i = 0; i < 10; i++) {
                context.waitTick();
            }

            context.takeScreenshot("05-mod-config-screen");

            context.setScreen(() -> null);
        }
    }
}
