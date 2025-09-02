package com.enjoythetrading.network;

import com.enjoythetrading.EnjoyTheTradingMod;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Packet sent from server to client to show trade request notification
 * Simple notification system for trade requests
 */
public class TradeRequestPacket {
    
    private final UUID requesterId;
    private final String requesterName;
    private final String message;
    
    public TradeRequestPacket(UUID requesterId, String requesterName, String message) {
        this.requesterId = requesterId;
        this.requesterName = requesterName;
        this.message = message;
    }
    
    public static void encode(TradeRequestPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUUID(packet.requesterId);
        buffer.writeUtf(packet.requesterName);
        buffer.writeUtf(packet.message);
    }
    
    public static TradeRequestPacket decode(FriendlyByteBuf buffer) {
        UUID requesterId = buffer.readUUID();
        String requesterName = buffer.readUtf();
        String message = buffer.readUtf();
        return new TradeRequestPacket(requesterId, requesterName, message);
    }
    
    public static void handle(TradeRequestPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            // Handle on client thread
            handleClientSide(packet);
        });
        context.setPacketHandled(true);
    }
    
    private static void handleClientSide(TradeRequestPacket packet) {
        try {
            // Show trade request notification
            var player = Minecraft.getInstance().player;
            if (player != null) {
                // Show in chat
                player.sendSystemMessage(Component.literal(packet.message));
                
                // TODO: Could show a GUI popup here later
                EnjoyTheTradingMod.LOGGER.info("Trade request from {}: {}", packet.requesterName, packet.message);
            }
        } catch (Exception e) {
            EnjoyTheTradingMod.LOGGER.error("Error handling trade request packet", e);
        }
    }
    
    // Getters for potential GUI usage
    public UUID getRequesterId() { return requesterId; }
    public String getRequesterName() { return requesterName; }
    public String getMessage() { return message; }
}