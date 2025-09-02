package com.enjoythetrading.network;

import com.enjoythetrading.EnjoyTheTradingMod;
import com.enjoythetrading.trading.TradeManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Packet sent from client to server for trade actions
 * Simple enum-based system for all trade actions
 */
public class TradeActionPacket {
    
    public enum Action {
        SET_ITEM,       // Set item in specific slot
        SET_COINS,      // Set coin amount
        TOGGLE_READY,   // Toggle ready state
        EXECUTE_TRADE,  // Execute the trade (initiator only)
        CANCEL_TRADE    // Cancel the trade
    }
    
    private final Action action;
    private final int slot;           // For SET_ITEM
    private final ItemStack item;     // For SET_ITEM  
    private final int coins;          // For SET_COINS
    
    // Constructor for SET_ITEM
    public TradeActionPacket(Action action, int slot, ItemStack item) {
        this.action = action;
        this.slot = slot;
        this.item = item.copy();
        this.coins = 0;
    }
    
    // Constructor for SET_COINS
    public TradeActionPacket(Action action, int coins) {
        this.action = action;
        this.slot = -1;
        this.item = ItemStack.EMPTY;
        this.coins = coins;
    }
    
    // Constructor for TOGGLE_READY, EXECUTE_TRADE, CANCEL_TRADE
    public TradeActionPacket(Action action) {
        this.action = action;
        this.slot = -1;
        this.item = ItemStack.EMPTY;
        this.coins = 0;
    }
    
    public static void encode(TradeActionPacket packet, FriendlyByteBuf buffer) {
        buffer.writeEnum(packet.action);
        buffer.writeInt(packet.slot);
        buffer.writeItem(packet.item);
        buffer.writeInt(packet.coins);
    }
    
    public static TradeActionPacket decode(FriendlyByteBuf buffer) {
        Action action = buffer.readEnum(Action.class);
        int slot = buffer.readInt();
        ItemStack item = buffer.readItem();
        int coins = buffer.readInt();
        
        // Reconstruct packet based on action
        switch (action) {
            case SET_ITEM:
                return new TradeActionPacket(action, slot, item);
            case SET_COINS:
                return new TradeActionPacket(action, coins);
            default:
                return new TradeActionPacket(action);
        }
    }
    
    public static void handle(TradeActionPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            var player = context.getSender();
            if (player != null) {
                handleServerSide(packet, player);
            }
        });
        context.setPacketHandled(true);
    }
    
    private static void handleServerSide(TradeActionPacket packet, net.minecraft.server.level.ServerPlayer player) {
        try {
            TradeManager tradeManager = TradeManager.getInstance();
            
            switch (packet.action) {
                case SET_ITEM:
                    tradeManager.setPlayerItem(player, packet.slot, packet.item);
                    break;
                    
                case SET_COINS:
                    tradeManager.setPlayerCoins(player, packet.coins);
                    break;
                    
                case TOGGLE_READY:
                    tradeManager.togglePlayerReady(player);
                    break;
                    
                case EXECUTE_TRADE:
                    tradeManager.executeTrade(player);
                    break;
                    
                case CANCEL_TRADE:
                    tradeManager.cancelTrade(player);
                    break;
            }
        } catch (Exception e) {
            EnjoyTheTradingMod.LOGGER.error("Error handling trade action", e);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cTrade action failed: " + e.getMessage()));
        }
    }
}