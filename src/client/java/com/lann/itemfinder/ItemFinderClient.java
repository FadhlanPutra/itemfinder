package com.lann.itemfinder;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@Mod(value = ItemFinderMod.MOD_ID, dist = Dist.CLIENT)
public class ItemFinderClient {
    private static BlockPos lastUsedPos = null;

    public ItemFinderClient(IEventBus modEventBus) {
        ItemFinderMod.LOGGER.info("ItemFinder client loaded!");
        modEventBus.addListener(this::registerKeyMappings);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(HudOverlay.class);
        NeoForge.EVENT_BUS.register(ParticleTrail.class);
        NeoForge.EVENT_BUS.register(ServerDetector.class);
    }

    private void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(KeyBindings.getOpenSearch());
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide()) {
            lastUsedPos = event.getPos();
        }
    }

    @SubscribeEvent
    public void onClientTick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        while (KeyBindings.getOpenSearch().consumeClick()) {
            if (client.player != null) {
                client.setScreen(new SearchScreen());
            }
        }
    }

    @SubscribeEvent
    public void onScreenInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> containerScreen)) return;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;

        BlockPos playerPos = client.player.blockPosition();
        BlockPos nearestPos = null;
        double nearestDistSq = Double.MAX_VALUE;
        for (BlockPos pos : HighlightRenderer.highlightedPositions.keySet()) {
            double distSq = playerPos.distSqr(pos);
            if (distSq <= 25.0 && distSq < nearestDistSq) {
                nearestDistSq = distSq;
                nearestPos = pos;
            }
        }
        if (nearestPos != null) {
            HighlightRenderer.highlightedPositions.remove(nearestPos);
            ParticleTrail.removeTarget(nearestPos);
            if (HighlightRenderer.highlightedPositions.isEmpty()) {
                HighlightRenderer.clearHighlights();
                ParticleTrail.clearAll();
            }
        }
    }

    @SubscribeEvent
    public void onScreenClose(ScreenEvent.Closing event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> containerScreen) {
            cacheOpenedContainer(Minecraft.getInstance(), containerScreen);
        }
    }

    private void cacheOpenedContainer(Minecraft client, AbstractContainerScreen<?> screen) {
        if (client.player == null || client.level == null) return;
        if (!CacheManager.isAvailable()) return;

        AbstractContainerMenu menu = screen.getMenu();
        Map<String, Integer> items = new HashMap<>();
        int containerSlots = menu.slots.size();
        int playerInvStart = containerSlots - 36;
        if (playerInvStart < 0) playerInvStart = 0;

        for (int i = 0; i < playerInvStart; i++) {
            ItemStack stack = menu.slots.get(i).getItem();
            if (!stack.isEmpty()) {
                String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                items.merge(id, stack.getCount(), Integer::sum);
            }
        }
        if (items.isEmpty() || lastUsedPos == null) return;

        BlockEntity be = client.level.getBlockEntity(lastUsedPos);
        if (be instanceof net.minecraft.world.Container) {
            String typeId = ContainerDisplayNames.blockId(be);
            CacheManager.cacheContainer(lastUsedPos, typeId, items);
        }
    }

    public static void init(IEventBus modEventBus) {
        // Kept for compatibility with the common entrypoint setup.
    }
}
