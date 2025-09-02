package com.enjoythetrading.trading;

import com.enjoythetrading.EnjoyTheTradingMod;
import com.enjoythetrading.config.TradeConfig;
import com.enjoythetrading.integration.EconomyIntegration;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/**
 * Atomic trade execution with full rollback support
 * Ensures no items or coins are lost if anything goes wrong
 */
public class TradeExecution {
    
    private final Trade trade;
    private final ServerPlayer initiator;
    private final ServerPlayer target;
    
    // Rollback tracking
    private final List<RollbackAction> rollbackActions = new ArrayList<>();
    
    public TradeExecution(Trade trade, ServerPlayer initiator, ServerPlayer target) {
        this.trade = trade;
        this.initiator = initiator;
        this.target = target;
    }
    
    /**
     * Execute the trade with full validation and rollback support
     */
    public void execute() throws Exception {
        try {
            // Phase 1: Validate everything
            validate();
            
            // Phase 2: Remove resources from both players
            removeResources();
            
            // Phase 3: Add resources to both players
            addResources();
            
            // Phase 4: Give XP rewards to both players
            giveXPRewards();
            
            // Success - clear rollback actions
            rollbackActions.clear();
            
        } catch (Exception e) {
            // Something went wrong - rollback everything
            rollback();
            throw e;
        }
    }
    
    private void validate() throws Exception {
        // Validate initiator has their items
        validatePlayerItems(initiator, trade.getItems(trade.getInitiatorId()));
        
        // Validate target has their items  
        validatePlayerItems(target, trade.getItems(trade.getTargetId()));
        
        // Validate coin balances
        validatePlayerCoins(initiator, trade.getCoins(trade.getInitiatorId()));
        validatePlayerCoins(target, trade.getCoins(trade.getTargetId()));
        
        // Validate inventory space
        validateInventorySpace(initiator, trade.getItems(trade.getTargetId()));
        validateInventorySpace(target, trade.getItems(trade.getInitiatorId()));
    }
    
    private void removeResources() throws Exception {
        // Remove items from initiator
        for (ItemStack item : trade.getItems(trade.getInitiatorId())) {
            if (!item.isEmpty()) {
                removeItemFromPlayer(initiator, item);
            }
        }
        
        // Remove items from target
        for (ItemStack item : trade.getItems(trade.getTargetId())) {
            if (!item.isEmpty()) {
                removeItemFromPlayer(target, item);
            }
        }
        
        // Remove coins
        int initiatorCoins = trade.getCoins(trade.getInitiatorId());
        int targetCoins = trade.getCoins(trade.getTargetId());
        
        if (initiatorCoins > 0) {
            removeCoinsFromPlayer(initiator, initiatorCoins);
        }
        
        if (targetCoins > 0) {
            removeCoinsFromPlayer(target, targetCoins);
        }
    }
    
    private void addResources() throws Exception {
        // Give initiator's items to target
        for (ItemStack item : trade.getItems(trade.getInitiatorId())) {
            if (!item.isEmpty()) {
                addItemToPlayer(target, item.copy());
            }
        }
        
        // Give target's items to initiator
        for (ItemStack item : trade.getItems(trade.getTargetId())) {
            if (!item.isEmpty()) {
                addItemToPlayer(initiator, item.copy());
            }
        }
        
        // Transfer coins
        int initiatorCoins = trade.getCoins(trade.getInitiatorId());
        int targetCoins = trade.getCoins(trade.getTargetId());
        
        if (initiatorCoins > 0) {
            addCoinsToPlayer(target, initiatorCoins);
        }
        
        if (targetCoins > 0) {
            addCoinsToPlayer(initiator, targetCoins);
        }
    }
    
    private void giveXPRewards() {
        int xpReward = TradeConfig.getTradeXPReward();
        if (xpReward > 0) {
            // Give XP to both players
            initiator.giveExperiencePoints(xpReward);
            target.giveExperiencePoints(xpReward);
            
            // Notify players
            initiator.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a+" + xpReward + " XP from trade!"));
            target.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a+" + xpReward + " XP from trade!"));
            
            EnjoyTheTradingMod.LOGGER.info("Gave {} XP to both players for completing trade", xpReward);
        }
    }
    
    // === Validation Methods ===
    
    private void validatePlayerItems(ServerPlayer player, List<ItemStack> items) throws Exception {
        var inventory = player.getInventory();
        Map<ItemStack, Integer> required = new HashMap<>();
        
        // Calculate required items
        for (ItemStack item : items) {
            if (!item.isEmpty()) {
                boolean found = false;
                for (ItemStack existing : required.keySet()) {
                    if (ItemStack.isSameItemSameTags(existing, item)) {
                        required.put(existing, required.get(existing) + item.getCount());
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    required.put(item.copy(), item.getCount());
                }
            }
        }
        
        // Check availability
        for (var entry : required.entrySet()) {
            ItemStack requiredItem = entry.getKey();
            int requiredCount = entry.getValue();
            int availableCount = 0;
            
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack invItem = inventory.getItem(i);
                if (ItemStack.isSameItemSameTags(invItem, requiredItem)) {
                    availableCount += invItem.getCount();
                }
            }
            
            if (availableCount < requiredCount) {
                throw new Exception(player.getName().getString() + " doesn't have enough " + 
                    requiredItem.getDisplayName().getString() + " (need " + requiredCount + ", have " + availableCount + ")");
            }
        }
    }
    
    private void validatePlayerCoins(ServerPlayer player, int coins) throws Exception {
        if (coins <= 0) return;
        
        if (!EconomyIntegration.isEconomyAvailable()) {
            throw new Exception("Economy system not available for coin trading");
        }
        
        int playerBalance = EconomyIntegration.getPlayerBalance(player.getUUID());
        if (playerBalance < coins) {
            throw new Exception(player.getName().getString() + " doesn't have enough coins (need " + coins + ", have " + playerBalance + ")");
        }
    }
    
    private void validateInventorySpace(ServerPlayer player, List<ItemStack> items) throws Exception {
        var inventory = player.getInventory();
        int emptySlots = 0;
        
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).isEmpty()) {
                emptySlots++;
            }
        }
        
        int nonEmptyItems = (int) items.stream().filter(item -> !item.isEmpty()).count();
        if (emptySlots < nonEmptyItems) {
            throw new Exception(player.getName().getString() + " doesn't have enough inventory space (need " + nonEmptyItems + " slots, have " + emptySlots + " empty)");
        }
    }
    
    // === Resource Manipulation Methods ===
    
    private void removeItemFromPlayer(ServerPlayer player, ItemStack item) throws Exception {
        var inventory = player.getInventory();
        int toRemove = item.getCount();
        List<SlotChange> removedFrom = new ArrayList<>();
        
        for (int i = 0; i < inventory.getContainerSize() && toRemove > 0; i++) {
            ItemStack invItem = inventory.getItem(i);
            if (ItemStack.isSameItemSameTags(invItem, item)) {
                int removeFromSlot = Math.min(toRemove, invItem.getCount());
                ItemStack originalItem = invItem.copy();
                
                invItem.shrink(removeFromSlot);
                toRemove -= removeFromSlot;
                
                // Track for rollback
                removedFrom.add(new SlotChange(i, originalItem, invItem.copy()));
            }
        }
        
        if (toRemove > 0) {
            throw new Exception("Failed to remove all items from " + player.getName().getString());
        }
        
        // Add rollback action
        rollbackActions.add(new ItemRollbackAction(player, removedFrom, true));
    }
    
    private void addItemToPlayer(ServerPlayer player, ItemStack item) throws Exception {
        boolean added = player.getInventory().add(item);
        if (!added) {
            throw new Exception("Failed to add item to " + player.getName().getString() + "'s inventory");
        }
        
        // Track for rollback
        rollbackActions.add(new ItemRollbackAction(player, Arrays.asList(new SlotChange(-1, ItemStack.EMPTY, item.copy())), false));
    }
    
    private void removeCoinsFromPlayer(ServerPlayer player, int coins) throws Exception {
        if (!EconomyIntegration.removeCoins(player.getUUID(), coins, "Trade with " + getOtherPlayer(player).getName().getString())) {
            throw new Exception("Failed to remove coins from " + player.getName().getString());
        }
        
        // Track for rollback
        rollbackActions.add(new CoinRollbackAction(player.getUUID(), coins, true));
    }
    
    private void addCoinsToPlayer(ServerPlayer player, int coins) throws Exception {
        if (!EconomyIntegration.addCoins(player.getUUID(), coins, "Trade with " + getOtherPlayer(player).getName().getString())) {
            throw new Exception("Failed to add coins to " + player.getName().getString());
        }
        
        // Track for rollback
        rollbackActions.add(new CoinRollbackAction(player.getUUID(), coins, false));
    }
    
    private ServerPlayer getOtherPlayer(ServerPlayer player) {
        return player == initiator ? target : initiator;
    }
    
    // === Rollback System ===
    
    private void rollback() {
        EnjoyTheTradingMod.LOGGER.warn("Rolling back trade transaction");
        
        // Execute rollback actions in reverse order
        for (int i = rollbackActions.size() - 1; i >= 0; i--) {
            try {
                rollbackActions.get(i).rollback();
            } catch (Exception e) {
                EnjoyTheTradingMod.LOGGER.error("Failed to rollback action", e);
            }
        }
        
        rollbackActions.clear();
    }
    
    // === Rollback Action Classes ===
    
    private interface RollbackAction {
        void rollback() throws Exception;
    }
    
    private static class SlotChange {
        final int slot;
        final ItemStack before;
        final ItemStack after;
        
        SlotChange(int slot, ItemStack before, ItemStack after) {
            this.slot = slot;
            this.before = before.copy();
            this.after = after.copy();
        }
    }
    
    private static class ItemRollbackAction implements RollbackAction {
        private final ServerPlayer player;
        private final List<SlotChange> changes;
        private final boolean wasRemoval;
        
        ItemRollbackAction(ServerPlayer player, List<SlotChange> changes, boolean wasRemoval) {
            this.player = player;
            this.changes = new ArrayList<>(changes);
            this.wasRemoval = wasRemoval;
        }
        
        @Override
        public void rollback() throws Exception {
            if (wasRemoval) {
                // Restore removed items
                for (SlotChange change : changes) {
                    if (change.slot >= 0) {
                        player.getInventory().setItem(change.slot, change.before.copy());
                    }
                }
            } else {
                // Remove added items
                for (SlotChange change : changes) {
                    var inventory = player.getInventory();
                    int toRemove = change.after.getCount();
                    
                    for (int i = 0; i < inventory.getContainerSize() && toRemove > 0; i++) {
                        ItemStack invItem = inventory.getItem(i);
                        if (ItemStack.isSameItemSameTags(invItem, change.after)) {
                            int removeFromSlot = Math.min(toRemove, invItem.getCount());
                            invItem.shrink(removeFromSlot);
                            toRemove -= removeFromSlot;
                        }
                    }
                }
            }
        }
    }
    
    private static class CoinRollbackAction implements RollbackAction {
        private final UUID playerId;
        private final int amount;
        private final boolean wasRemoval;
        
        CoinRollbackAction(UUID playerId, int amount, boolean wasRemoval) {
            this.playerId = playerId;
            this.amount = amount;
            this.wasRemoval = wasRemoval;
        }
        
        @Override
        public void rollback() throws Exception {
            if (wasRemoval) {
                // Restore removed coins
                EconomyIntegration.addCoins(playerId, amount, "Trade rollback");
            } else {
                // Remove added coins
                EconomyIntegration.removeCoins(playerId, amount, "Trade rollback");
            }
        }
    }
}