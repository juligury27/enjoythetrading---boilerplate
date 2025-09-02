package com.enjoythetrading.network;

import com.enjoythetrading.EnjoyTheTradingMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Clean, simple network handler for trading
 * Only 3 packet types - keeps it simple and reliable
 */
public class NetworkHandler {
    private static final String PROTOCOL_VERSION = "1";
    
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(EnjoyTheTradingMod.MODID, "main"),
        () -> PROTOCOL_VERSION,
        PROTOCOL_VERSION::equals,
        PROTOCOL_VERSION::equals
    );
    
    private static int packetId = 0;
    
    public static void register() {
        EnjoyTheTradingMod.LOGGER.info("Registering network packets...");
        
        // Packet 1: Trade Update (server -> client)
        INSTANCE.messageBuilder(TradeUpdatePacket.class, packetId++)
            .encoder(TradeUpdatePacket::encode)
            .decoder(TradeUpdatePacket::decode)
            .consumerMainThread(TradeUpdatePacket::handle)
            .add();
        
        // Packet 2: Trade Action (client -> server) 
        INSTANCE.messageBuilder(TradeActionPacket.class, packetId++)
            .encoder(TradeActionPacket::encode)
            .decoder(TradeActionPacket::decode)
            .consumerMainThread(TradeActionPacket::handle)
            .add();
        
        // Packet 3: Trade Request (server -> client)
        INSTANCE.messageBuilder(TradeRequestPacket.class, packetId++)
            .encoder(TradeRequestPacket::encode)
            .decoder(TradeRequestPacket::decode)
            .consumerMainThread(TradeRequestPacket::handle)
            .add();
        
        EnjoyTheTradingMod.LOGGER.info("Network packets registered successfully");
    }
    
    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
    
    public static <MSG> void sendToServer(MSG message) {
        INSTANCE.sendToServer(message);
    }
}