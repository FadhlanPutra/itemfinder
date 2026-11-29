package com.lann.itemfinder;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ItemFinderMod.MOD_ID)
public class ItemFinderMod {
    public static final String MOD_ID = "itemfinder";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public ItemFinderMod(IEventBus modEventBus, net.neoforged.fml.ModContainer modContainer) {
        ConfigManager.load();
        modEventBus.addListener(this::registerPayloadHandlers);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);

        LOGGER.info("ItemFinder loaded!");
    }

    private void registerPayloadHandlers(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(SearchPacket.TYPE, SearchPacket.STREAM_CODEC, ServerNetworkHandler::handle);
        registrar.playToClient(SearchResultPacket.TYPE, SearchResultPacket.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> ClientNetworkHandler.handleResult(payload)));
        registrar.playToClient(ServerStatusPacket.TYPE, ServerStatusPacket.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(ServerDetector::markServerHasMod));
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new ServerStatusPacket());
        }
    }
}
