package com.enjoythetrading.network;

import com.enjoythetrading.EnjoyTheTradingMod;
import com.enjoythetrading.trading.Trade;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Packet sent from server to client to update trade state
 * This is the ONLY packet that updates the client-side GUI
 */
public class TradeUpdatePacket {
    
    public enum Type {
        OPEN_TRADE,     // Open trade GUI with initial data
        UPDATE_TRADE,   // Update existing trade
        CLOSE_TRADE     // Close trade GUI
    }
    
    private Type type;
    private UUID tradeId;
    private String otherPlayerName;
    private UUID initiatorId; // To determine which player can confirm
    
    // Trade data (only used for OPEN_TRADE and UPDATE_TRADE)
    private List<ItemStack> initiatorItems;
    private List<ItemStack> targetItems;
    private int initiatorCoins;
    private int targetCoins;
    private boolean initiatorReady;
    private boolean targetReady;
    
    // Constructor for OPEN_TRADE and UPDATE_TRADE
    public TradeUpdatePacket(Type type, Trade trade, String otherPlayerName) {
        this.type = type;
        this.tradeId = trade.getTradeId();
        this.otherPlayerName = otherPlayerName;
        this.initiatorId = trade.getInitiatorId();
        this.initiatorItems = new ArrayList<>(trade.getItems(trade.getInitiatorId()));
        this.targetItems = new ArrayList<>(trade.getItems(trade.getTargetId()));
        this.initiatorCoins = trade.getCoins(trade.getInitiatorId());
        this.targetCoins = trade.getCoins(trade.getTargetId());
        this.initiatorReady = trade.isReady(trade.getInitiatorId());
        this.targetReady = trade.isReady(trade.getTargetId());
    }
    
    // Constructor for CLOSE_TRADE
    public TradeUpdatePacket(UUID tradeId) {
        this.type = Type.CLOSE_TRADE;
        this.tradeId = tradeId;
        this.otherPlayerName = "";
        this.initiatorItems = new ArrayList<>();
        this.targetItems = new ArrayList<>();
        this.initiatorCoins = 0;
        this.targetCoins = 0;
        this.initiatorReady = false;
        this.targetReady = false;
    }
    
    // Empty constructor for packet decoding
    public TradeUpdatePacket() {
        this.initiatorItems = new ArrayList<>();
        this.targetItems = new ArrayList<>();
    }
    
    public static void encode(TradeUpdatePacket packet, FriendlyByteBuf buffer) {
        buffer.writeEnum(packet.type);
        buffer.writeUUID(packet.tradeId);
        
        if (packet.type != Type.CLOSE_TRADE) {
            buffer.writeUtf(packet.otherPlayerName);
            buffer.writeUUID(packet.initiatorId);
            
            // Write initiator items
            buffer.writeInt(packet.initiatorItems.size());
            for (ItemStack item : packet.initiatorItems) {
                buffer.writeItem(item);
            }
            
            // Write target items
            buffer.writeInt(packet.targetItems.size());
            for (ItemStack item : packet.targetItems) {
                buffer.writeItem(item);
            }
            
            buffer.writeInt(packet.initiatorCoins);
            buffer.writeInt(packet.targetCoins);
            buffer.writeBoolean(packet.initiatorReady);
            buffer.writeBoolean(packet.targetReady);
        }
    }
    
    public static TradeUpdatePacket decode(FriendlyByteBuf buffer) {
        TradeUpdatePacket packet = new TradeUpdatePacket();
        
        packet.type = buffer.readEnum(Type.class);
        packet.tradeId = buffer.readUUID();
        
        if (packet.type == Type.CLOSE_TRADE) {
            return packet;
        }
        
        packet.otherPlayerName = buffer.readUtf();
        packet.initiatorId = buffer.readUUID();
        
        // Read initiator items
        int initiatorItemCount = buffer.readInt();
        for (int i = 0; i < initiatorItemCount; i++) {
            packet.initiatorItems.add(buffer.readItem());
        }
        
        // Read target items
        int targetItemCount = buffer.readInt();
        for (int i = 0; i < targetItemCount; i++) {
            packet.targetItems.add(buffer.readItem());
        }
        
        packet.initiatorCoins = buffer.readInt();
        packet.targetCoins = buffer.readInt();
        packet.initiatorReady = buffer.readBoolean();
        packet.targetReady = buffer.readBoolean();
        
        return packet;
    }
    
    public static void handle(TradeUpdatePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            // Handle on client thread
            handleClientSide(packet);
        });
        context.setPacketHandled(true);
    }
    
    private static void handleClientSide(TradeUpdatePacket packet) {
        try {
            switch (packet.type) {
                case OPEN_TRADE:
                    // Open trade GUI
                    openTradeGui(packet);
                    break;
                    
                case UPDATE_TRADE:
                    // Update existing trade GUI
                    updateTradeGui(packet);
                    break;
                    
                case CLOSE_TRADE:
                    // Close trade GUI
                    closeTradeGui();
                    break;
            }
        } catch (Exception e) {
            EnjoyTheTradingMod.LOGGER.error("Error handling trade update packet", e);
        }
    }
    
    private static void openTradeGui(TradeUpdatePacket packet) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            com.enjoythetrading.client.ClientTradeHandler.openTradeGui(
                packet.tradeId, packet.otherPlayerName, packet.initiatorId,
                packet.initiatorItems, packet.targetItems,
                packet.initiatorCoins, packet.targetCoins,
                packet.initiatorReady, packet.targetReady
            );
        });
    }
    
    private static void updateTradeGui(TradeUpdatePacket packet) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            com.enjoythetrading.client.ClientTradeHandler.updateTradeGui(
                packet.initiatorId, packet.initiatorItems, packet.targetItems,
                packet.initiatorCoins, packet.targetCoins,
                packet.initiatorReady, packet.targetReady
            );
        });
    }
    
    private static void closeTradeGui() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            com.enjoythetrading.client.ClientTradeHandler.closeTradeGui();
        });
    }
    
    // Getters for GUI usage
    public UUID getTradeId() { return tradeId; }
    public String getOtherPlayerName() { return otherPlayerName; }
    public List<ItemStack> getInitiatorItems() { return initiatorItems; }
    public List<ItemStack> getTargetItems() { return targetItems; }
    public int getInitiatorCoins() { return initiatorCoins; }
    public int getTargetCoins() { return targetCoins; }
    public boolean isInitiatorReady() { return initiatorReady; }
    public boolean isTargetReady() { return targetReady; }
}