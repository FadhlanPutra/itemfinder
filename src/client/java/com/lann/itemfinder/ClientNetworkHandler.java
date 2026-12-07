package com.lann.itemfinder;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class ClientNetworkHandler {

    public static java.util.function.Consumer<java.util.List<StorageScanner.SearchResult>> onResultReceived;

    public static void handleResult(SearchResultPacket payload) {
        ItemFinderMod.LOGGER.info("[ItemFinder] S2C SearchResultPacket received with " + payload.results.size() + " results");
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            if (onResultReceived != null) {
                onResultReceived.accept(payload.results);
            } else {
                ItemFinderMod.LOGGER.warn("[ItemFinder] S2C arrived but onResultReceived is null (no active search?)");
            }
        });
    }

    public static void sendSearchAllRequest(String query) {
        ItemFinderMod.LOGGER.info("[ItemFinder] C2S sendSearchAllRequest query='" + query + "'");
        ClientPacketDistributor.sendToServer(new SearchPacket("*" + query)); // prefix * = contains mode
    }

    public static void sendSearchExactRequest(String itemId) {
        ItemFinderMod.LOGGER.info("[ItemFinder] C2S sendSearchExactRequest itemId='" + itemId + "'");
        ClientPacketDistributor.sendToServer(new SearchPacket(itemId));
    }

    public static void sendSearchSuffixRequest(String suffix) {
        ItemFinderMod.LOGGER.info("[ItemFinder] C2S sendSearchSuffixRequest suffix='" + suffix + "'");
        ClientPacketDistributor.sendToServer(new SearchPacket("~" + suffix));
    }
}
