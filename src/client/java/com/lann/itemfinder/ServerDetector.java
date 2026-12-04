package com.lann.itemfinder;

import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

public class ServerDetector {
    private static boolean serverHasMod = false;
    private static String currentAddress = "singleplayer";

    public static boolean serverHasMod() {
        return serverHasMod;
    }

    public static void markServerHasMod() {
        serverHasMod = true;
        ItemFinderMod.LOGGER.info("[ItemFinder] Server has mod: true");
    }

    public static void register() {
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        var serverData = Minecraft.getInstance().getCurrentServer();
        currentAddress = serverData != null ? serverData.ip : "singleplayer";
        serverHasMod = false;
        CacheManager.onJoinServer(currentAddress);

        if (Minecraft.getInstance().level != null) {
            CacheManager.onChangeDimension(
                Minecraft.getInstance().level.dimension().identifier().toString()
            );
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        serverHasMod = false;
        CacheManager.onLeaveServer();
    }
}
