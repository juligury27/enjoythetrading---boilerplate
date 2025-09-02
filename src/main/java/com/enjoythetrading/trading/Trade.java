package com.enjoythetrading.trading;

import net.minecraft.world.item.ItemStack;
import java.util.*;

/**
 * Simple, clean trade data model
 * Represents a trade between two players
 */
public class Trade {
    
    // Trade identification
    private final UUID tradeId;
    private final UUID initiatorId;
    private final UUID targetId;
    private final String initiatorName;
    private final String targetName;
    
    // Trade state
    private TradeState state;
    private long createdTime;
    
    // Trade contents - maximum 4 items per player
    private final List<ItemStack> initiatorItems;
    private final List<ItemStack> targetItems;
    private int initiatorCoins;
    private int targetCoins;
    
    // Ready states
    private boolean initiatorReady;
    private boolean targetReady;
    
    public Trade(UUID initiatorId, UUID targetId, String initiatorName, String targetName) {
        this.tradeId = UUID.randomUUID();
        this.initiatorId = initiatorId;
        this.targetId = targetId;
        this.initiatorName = initiatorName;
        this.targetName = targetName;
        
        this.state = TradeState.DRAFTING;
        this.createdTime = System.currentTimeMillis();
        
        this.initiatorItems = new ArrayList<>(4);
        this.targetItems = new ArrayList<>(4);
        this.initiatorCoins = 0;
        this.targetCoins = 0;
        
        this.initiatorReady = false;
        this.targetReady = false;
        
        // Initialize with empty items
        for (int i = 0; i < 4; i++) {
            this.initiatorItems.add(ItemStack.EMPTY);
            this.targetItems.add(ItemStack.EMPTY);
        }
    }
    
    // === Getters ===
    public UUID getTradeId() { return tradeId; }
    public UUID getInitiatorId() { return initiatorId; }
    public UUID getTargetId() { return targetId; }
    public String getInitiatorName() { return initiatorName; }
    public String getTargetName() { return targetName; }
    public TradeState getState() { return state; }
    public long getCreatedTime() { return createdTime; }
    
    /**
     * Get items for a specific player
     */
    public List<ItemStack> getItems(UUID playerId) {
        if (playerId.equals(initiatorId)) {
            return initiatorItems;
        } else if (playerId.equals(targetId)) {
            return targetItems;
        } else {
            throw new IllegalArgumentException("Player not part of this trade: " + playerId);
        }
    }
    
    /**
     * Get coins for a specific player
     */
    public int getCoins(UUID playerId) {
        if (playerId.equals(initiatorId)) {
            return initiatorCoins;
        } else if (playerId.equals(targetId)) {
            return targetCoins;
        } else {
            throw new IllegalArgumentException("Player not part of this trade: " + playerId);
        }
    }
    
    /**
     * Check if player is ready
     */
    public boolean isReady(UUID playerId) {
        if (playerId.equals(initiatorId)) {
            return initiatorReady;
        } else if (playerId.equals(targetId)) {
            return targetReady;
        } else {
            return false;
        }
    }
    
    /**
     * Get the other player's ID
     */
    public UUID getOtherPlayer(UUID playerId) {
        if (playerId.equals(initiatorId)) {
            return targetId;
        } else if (playerId.equals(targetId)) {
            return initiatorId;
        } else {
            throw new IllegalArgumentException("Player not part of this trade: " + playerId);
        }
    }
    
    /**
     * Get the other player's name
     */
    public String getOtherPlayerName(UUID playerId) {
        if (playerId.equals(initiatorId)) {
            return targetName;
        } else if (playerId.equals(targetId)) {
            return initiatorName;
        } else {
            throw new IllegalArgumentException("Player not part of this trade: " + playerId);
        }
    }
    
    // === Setters ===
    
    /**
     * Set item in specific slot for player
     */
    public void setItem(UUID playerId, int slot, ItemStack item) {
        if (slot < 0 || slot >= 4) {
            throw new IllegalArgumentException("Invalid slot: " + slot);
        }
        
        List<ItemStack> playerItems = getItems(playerId);
        playerItems.set(slot, item.copy());
        
        // Reset ready states when items change
        resetReadyStates();
    }
    
    /**
     * Set coins for player
     */
    public void setCoins(UUID playerId, int coins) {
        if (coins < 0) {
            throw new IllegalArgumentException("Coins cannot be negative");
        }
        
        if (playerId.equals(initiatorId)) {
            this.initiatorCoins = coins;
        } else if (playerId.equals(targetId)) {
            this.targetCoins = coins;
        } else {
            throw new IllegalArgumentException("Player not part of this trade: " + playerId);
        }
        
        // Reset ready states when coins change
        resetReadyStates();
    }
    
    /**
     * Set ready state for player
     */
    public void setReady(UUID playerId, boolean ready) {
        if (playerId.equals(initiatorId)) {
            this.initiatorReady = ready;
        } else if (playerId.equals(targetId)) {
            this.targetReady = ready;
        } else {
            throw new IllegalArgumentException("Player not part of this trade: " + playerId);
        }
    }
    
    /**
     * Reset both players' ready states
     */
    private void resetReadyStates() {
        this.initiatorReady = false;
        this.targetReady = false;
    }
    
    // === Trade State Management ===
    
    /**
     * Check if both players are ready
     */
    public boolean areBothReady() {
        return initiatorReady && targetReady;
    }
    
    /**
     * Check if trade can be executed
     */
    public boolean canExecute() {
        return state == TradeState.DRAFTING && areBothReady();
    }
    
    /**
     * Mark trade as executing
     */
    public void startExecution() {
        if (!canExecute()) {
            throw new IllegalStateException("Trade cannot be executed in current state");
        }
        this.state = TradeState.EXECUTING;
    }
    
    /**
     * Mark trade as completed
     */
    public void complete() {
        this.state = TradeState.COMPLETED;
    }
    
    /**
     * Cancel the trade
     */
    public void cancel() {
        this.state = TradeState.CANCELLED;
    }
    
    /**
     * Check if player is part of this trade
     */
    public boolean hasPlayer(UUID playerId) {
        return playerId.equals(initiatorId) || playerId.equals(targetId);
    }
    
    /**
     * Check if trade has expired (30 minutes)
     */
    public boolean isExpired() {
        return System.currentTimeMillis() - createdTime > 30 * 60 * 1000; // 30 minutes
    }
    
    /**
     * Get a summary of the trade for logging
     */
    @Override
    public String toString() {
        return String.format("Trade[%s: %s <-> %s, State: %s, Items: %d/%d, Coins: %d/%d, Ready: %s/%s]",
            tradeId.toString().substring(0, 8),
            initiatorName, targetName,
            state,
            countNonEmptyItems(initiatorItems), countNonEmptyItems(targetItems),
            initiatorCoins, targetCoins,
            initiatorReady, targetReady);
    }
    
    private int countNonEmptyItems(List<ItemStack> items) {
        return (int) items.stream().filter(item -> !item.isEmpty()).count();
    }
    
    /**
     * Trade state enumeration
     */
    public enum TradeState {
        DRAFTING,   // Players are setting up the trade
        EXECUTING,  // Trade is being processed
        COMPLETED,  // Trade finished successfully
        CANCELLED   // Trade was cancelled
    }
}