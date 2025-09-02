package com.enjoythetrading.trading;

import com.enjoythetrading.EnjoyTheTradingMod;
import com.enjoythetrading.integration.EconomyIntegration;
import com.enjoythetrading.network.NetworkHandler;
import com.enjoythetrading.network.TradeRequestPacket;
import com.enjoythetrading.network.TradeUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side trade manager - clean and simple
 * Handles all trade logic and coordinates with clients
 */
public class TradeManager {
    
    private static TradeManager instance;
    
    // Active trades by trade ID
    private final Map<UUID, Trade> activeTrades = new ConcurrentHashMap<>();
    
    // Player to trade mapping for quick lookup
    private final Map<UUID, UUID> playerToTrade = new ConcurrentHashMap<>();
    
    // Pending trade requests (requester -> target)
    private final Map<UUID, TradeRequest> pendingRequests = new ConcurrentHashMap<>();
    
    private TradeManager() {}
    
    public static void initialize() {
        if (instance == null) {
            instance = new TradeManager();
            EconomyIntegration.initialize();
            EnjoyTheTradingMod.LOGGER.info("TradeManager initialized");
        }
    }
    
    public static TradeManager getInstance() {
        if (instance == null) {
            initialize();
        }
        return instance;
    }
    
    // === Trade Request System ===
    
    /**
     * Send a trade request from one player to another
     */
    public boolean sendTradeRequest(ServerPlayer requester, ServerPlayer target) {
        UUID requesterId = requester.getUUID();
        UUID targetId = target.getUUID();
        
        // Validation
        if (requesterId.equals(targetId)) {
            requester.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou cannot trade with yourself!"));
            return false;
        }
        
        if (isPlayerInTrade(requesterId) || isPlayerInTrade(targetId)) {
            requester.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cOne of you is already in a trade!"));
            return false;
        }
        
        if (pendingRequests.containsKey(requesterId)) {
            requester.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou already have a pending trade request!"));
            return false;
        }
        
        // Create and store request
        TradeRequest request = new TradeRequest(requesterId, targetId, requester.getName().getString(), target.getName().getString());
        pendingRequests.put(requesterId, request);
        
        // Send notification to target
        String message = String.format("§e%s wants to trade with you! Use /etrade accept %s to accept.", requester.getName().getString(), requester.getName().getString());
        NetworkHandler.sendToPlayer(new TradeRequestPacket(requesterId, requester.getName().getString(), message), target);
        
        // Confirm to requester
        requester.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aTrade request sent to " + target.getName().getString()));
        
        EnjoyTheTradingMod.LOGGER.info("Trade request: {} -> {}", requester.getName().getString(), target.getName().getString());
        return true;
    }
    
    /**
     * Accept a trade request
     */
    public boolean acceptTradeRequest(ServerPlayer accepter, String requesterName) {
        // Find the request
        TradeRequest request = null;
        ServerPlayer requester = null;
        
        for (TradeRequest req : pendingRequests.values()) {
            if (req.getTargetId().equals(accepter.getUUID()) && req.getRequesterName().equalsIgnoreCase(requesterName)) {
                request = req;
                requester = accepter.getServer().getPlayerList().getPlayer(req.getRequesterId());
                break;
            }
        }
        
        if (request == null) {
            accepter.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cNo pending trade request from " + requesterName));
            return false;
        }
        
        if (requester == null) {
            accepter.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cThat player is no longer online"));
            return false;
        }
        
        // Remove the request
        pendingRequests.remove(request.getRequesterId());
        
        // Create the trade
        return createTrade(requester, accepter);
    }
    
    /**
     * Create a new trade between two players
     */
    private boolean createTrade(ServerPlayer initiator, ServerPlayer target) {
        UUID initiatorId = initiator.getUUID();
        UUID targetId = target.getUUID();
        
        // Final validation
        if (isPlayerInTrade(initiatorId) || isPlayerInTrade(targetId)) {
            return false;
        }
        
        // Create trade
        Trade trade = new Trade(initiatorId, targetId, initiator.getName().getString(), target.getName().getString());
        activeTrades.put(trade.getTradeId(), trade);
        playerToTrade.put(initiatorId, trade.getTradeId());
        playerToTrade.put(targetId, trade.getTradeId());
        
        // Send GUI open packets to both players
        NetworkHandler.sendToPlayer(new TradeUpdatePacket(TradeUpdatePacket.Type.OPEN_TRADE, trade, target.getName().getString()), initiator);
        NetworkHandler.sendToPlayer(new TradeUpdatePacket(TradeUpdatePacket.Type.OPEN_TRADE, trade, initiator.getName().getString()), target);
        
        // Notify both players
        initiator.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aTrade started with " + target.getName().getString() + "!"));
        target.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aTrade started with " + initiator.getName().getString() + "!"));
        
        EnjoyTheTradingMod.LOGGER.info("Trade created: {} <-> {} (ID: {})", initiator.getName().getString(), target.getName().getString(), trade.getTradeId());
        return true;
    }
    
    // === Trade Actions ===
    
    /**
     * Set item for player in trade
     */
    public void setPlayerItem(ServerPlayer player, int slot, ItemStack item) {
        Trade trade = getPlayerTrade(player.getUUID());
        if (trade == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou are not in a trade!"));
            return;
        }
        
        // Validate slot
        if (slot < 0 || slot >= 4) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cInvalid trade slot!"));
            return;
        }
        
        // Validate item (check if player has it in inventory)
        if (!item.isEmpty() && !hasItemInInventory(player, item)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou don't have that item!"));
            return;
        }
        
        // Update trade
        trade.setItem(player.getUUID(), slot, item);
        
        // Broadcast update
        broadcastTradeUpdate(trade);
        
        EnjoyTheTradingMod.LOGGER.debug("Player {} set item in slot {}: {}", player.getName().getString(), slot, item.getDisplayName().getString());
    }
    
    /**
     * Set coins for player in trade
     */
    public void setPlayerCoins(ServerPlayer player, int coins) {
        Trade trade = getPlayerTrade(player.getUUID());
        if (trade == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou are not in a trade!"));
            return;
        }
        
        if (coins < 0) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cCoin amount cannot be negative!"));
            return;
        }
        
        // Check if player has enough coins
        if (coins > 0 && EconomyIntegration.isEconomyAvailable()) {
            int playerBalance = EconomyIntegration.getPlayerBalance(player.getUUID());
            if (coins > playerBalance) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou don't have enough coins! (Have: " + playerBalance + ", Need: " + coins + ")"));
                return;
            }
        } else if (coins > 0 && !EconomyIntegration.isEconomyAvailable()) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cCoin trading is not available (no economy mod detected)"));
            return;
        }
        
        // Update trade
        trade.setCoins(player.getUUID(), coins);
        
        // Broadcast update
        broadcastTradeUpdate(trade);
        
        EnjoyTheTradingMod.LOGGER.debug("Player {} set coins: {}", player.getName().getString(), coins);
    }
    
    /**
     * Toggle player ready state
     */
    public void togglePlayerReady(ServerPlayer player) {
        Trade trade = getPlayerTrade(player.getUUID());
        if (trade == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou are not in a trade!"));
            return;
        }
        
        boolean wasReady = trade.isReady(player.getUUID());
        trade.setReady(player.getUUID(), !wasReady);
        
        // Broadcast update
        broadcastTradeUpdate(trade);
        
        if (!wasReady) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aYou are ready to trade!"));
        } else {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§eReady status cancelled"));
        }
        
        EnjoyTheTradingMod.LOGGER.debug("Player {} ready state: {}", player.getName().getString(), !wasReady);
    }
    
    /**
     * Execute trade (initiator only)
     */
    public void executeTrade(ServerPlayer player) {
        Trade trade = getPlayerTrade(player.getUUID());
        if (trade == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou are not in a trade!"));
            return;
        }
        
        // Only initiator can execute
        if (!player.getUUID().equals(trade.getInitiatorId())) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cOnly the trade initiator can confirm the trade!"));
            return;
        }
        
        // Check if trade can be executed
        if (!trade.canExecute()) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cBoth players must be ready before executing the trade!"));
            return;
        }
        
        // Execute the trade
        executeTradeInternal(trade);
    }
    
    /**
     * Cancel trade
     */
    public void cancelTrade(ServerPlayer player) {
        Trade trade = getPlayerTrade(player.getUUID());
        if (trade == null) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou are not in a trade!"));
            return;
        }
        
        cancelTradeInternal(trade, player.getName().getString() + " cancelled the trade");
    }
    
    /**
     * Handle player disconnection during trade
     * Different from normal cancel - doesn't notify the disconnected player
     */
    public void handlePlayerDisconnect(ServerPlayer disconnectedPlayer) {
        Trade trade = getPlayerTrade(disconnectedPlayer.getUUID());
        if (trade == null) return;
        
        // Get the other player
        UUID otherPlayerId = trade.getOtherPlayer(disconnectedPlayer.getUUID());
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        
        if (server != null) {
            ServerPlayer otherPlayer = server.getPlayerList().getPlayer(otherPlayerId);
            if (otherPlayer != null) {
                // Notify the remaining player
                otherPlayer.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                    "§c" + disconnectedPlayer.getName().getString() + " disconnected - trade cancelled"));
                
                // Close their GUI
                NetworkHandler.sendToPlayer(new TradeUpdatePacket(trade.getTradeId()), otherPlayer);
            }
        }
        
        // Clean up the trade
        trade.cancel();
        cleanupTrade(trade.getTradeId());
        
        EnjoyTheTradingMod.LOGGER.info("Cleaned up trade due to player disconnect: {}", trade);
    }
    
    // === Internal Methods ===
    
    private void executeTradeInternal(Trade trade) {
        try {
            trade.startExecution();
            
            var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
            if (server == null) {
                throw new RuntimeException("Server not available");
            }
            
            ServerPlayer initiator = server.getPlayerList().getPlayer(trade.getInitiatorId());
            ServerPlayer target = server.getPlayerList().getPlayer(trade.getTargetId());
            
            if (initiator == null || target == null) {
                throw new RuntimeException("One or both players are offline");
            }
            
            // Execute atomic transaction
            TradeExecution execution = new TradeExecution(trade, initiator, target);
            execution.execute();
            
            // Mark trade as completed
            trade.complete();
            
            // Notify both players
            initiator.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aTrade completed successfully!"));
            target.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aTrade completed successfully!"));
            
            // Close GUIs
            NetworkHandler.sendToPlayer(new TradeUpdatePacket(trade.getTradeId()), initiator);
            NetworkHandler.sendToPlayer(new TradeUpdatePacket(trade.getTradeId()), target);
            
            // Clean up
            cleanupTrade(trade.getTradeId());
            
            EnjoyTheTradingMod.LOGGER.info("Trade executed successfully: {}", trade);
            
        } catch (Exception e) {
            EnjoyTheTradingMod.LOGGER.error("Trade execution failed: {}", trade, e);
            cancelTradeInternal(trade, "Trade failed: " + e.getMessage());
        }
    }
    
    private void cancelTradeInternal(Trade trade, String reason) {
        trade.cancel();
        
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            ServerPlayer initiator = server.getPlayerList().getPlayer(trade.getInitiatorId());
            ServerPlayer target = server.getPlayerList().getPlayer(trade.getTargetId());
            
            if (initiator != null) {
                initiator.sendSystemMessage(net.minecraft.network.chat.Component.literal("§c" + reason));
                NetworkHandler.sendToPlayer(new TradeUpdatePacket(trade.getTradeId()), initiator);
            }
            if (target != null) {
                target.sendSystemMessage(net.minecraft.network.chat.Component.literal("§c" + reason));
                NetworkHandler.sendToPlayer(new TradeUpdatePacket(trade.getTradeId()), target);
            }
        }
        
        cleanupTrade(trade.getTradeId());
        EnjoyTheTradingMod.LOGGER.info("Trade cancelled: {} - {}", trade, reason);
    }
    
    private void broadcastTradeUpdate(Trade trade) {
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            ServerPlayer initiator = server.getPlayerList().getPlayer(trade.getInitiatorId());
            ServerPlayer target = server.getPlayerList().getPlayer(trade.getTargetId());
            
            if (initiator != null) {
                NetworkHandler.sendToPlayer(new TradeUpdatePacket(TradeUpdatePacket.Type.UPDATE_TRADE, trade, target.getName().getString()), initiator);
            }
            if (target != null) {
                NetworkHandler.sendToPlayer(new TradeUpdatePacket(TradeUpdatePacket.Type.UPDATE_TRADE, trade, initiator.getName().getString()), target);
            }
        }
    }
    
    private boolean hasItemInInventory(ServerPlayer player, ItemStack item) {
        var inventory = player.getInventory();
        int needed = item.getCount();
        
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack invItem = inventory.getItem(i);
            if (ItemStack.isSameItemSameTags(invItem, item)) {
                needed -= invItem.getCount();
                if (needed <= 0) {
                    return true;
                }
            }
        }
        return false;
    }
    
    private void cleanupTrade(UUID tradeId) {
        Trade trade = activeTrades.remove(tradeId);
        if (trade != null) {
            playerToTrade.remove(trade.getInitiatorId());
            playerToTrade.remove(trade.getTargetId());
        }
    }
    
    // === Utility Methods ===
    
    public boolean isPlayerInTrade(UUID playerId) {
        return playerToTrade.containsKey(playerId);
    }
    
    private Trade getPlayerTrade(UUID playerId) {
        UUID tradeId = playerToTrade.get(playerId);
        return tradeId != null ? activeTrades.get(tradeId) : null;
    }
    
    /**
     * Get detailed trade information for a player
     */
    public String getTradeInfo(ServerPlayer player) {
        Trade trade = getPlayerTrade(player.getUUID());
        if (trade == null) {
            return "§cYou are not in a trade!";
        }
        
        StringBuilder info = new StringBuilder();
        info.append("§6=== Trade Information ===\n");
        info.append("§eTrading with: §f").append(trade.getOtherPlayerName(player.getUUID())).append("\n");
        info.append("§eState: §f").append(trade.getState()).append("\n\n");
        
        // Your items
        info.append("§aYour Items:\n");
        var yourItems = trade.getItems(player.getUUID());
        for (int i = 0; i < 4; i++) {
            ItemStack item = yourItems.get(i);
            if (item.isEmpty()) {
                info.append("  §7Slot ").append(i).append(": §8Empty\n");
            } else {
                info.append("  §7Slot ").append(i).append(": §f").append(item.getDisplayName().getString())
                    .append(" §7x").append(item.getCount()).append("\n");
            }
        }
        
        // Your coins
        int yourCoins = trade.getCoins(player.getUUID());
        info.append("  §7Coins: §e").append(yourCoins).append("\n");
        
        // Your ready state
        info.append("  §7Ready: ").append(trade.isReady(player.getUUID()) ? "§aYes" : "§cNo").append("\n\n");
        
        // Other player's items
        UUID otherPlayerId = trade.getOtherPlayer(player.getUUID());
        info.append("§c").append(trade.getOtherPlayerName(player.getUUID())).append("'s Items:\n");
        var theirItems = trade.getItems(otherPlayerId);
        for (int i = 0; i < 4; i++) {
            ItemStack item = theirItems.get(i);
            if (item.isEmpty()) {
                info.append("  §7Slot ").append(i).append(": §8Empty\n");
            } else {
                info.append("  §7Slot ").append(i).append(": §f").append(item.getDisplayName().getString())
                    .append(" §7x").append(item.getCount()).append("\n");
            }
        }
        
        // Their coins
        int theirCoins = trade.getCoins(otherPlayerId);
        info.append("  §7Coins: §e").append(theirCoins).append("\n");
        
        // Their ready state
        info.append("  §7Ready: ").append(trade.isReady(otherPlayerId) ? "§aYes" : "§cNo").append("\n\n");
        
        // Trade status
        if (trade.canExecute()) {
            info.append("§aTrade ready! Use /etrade confirm to execute (initiator only)");
        } else {
            info.append("§eWaiting for both players to be ready...");
        }
        
        return info.toString();
    }
    
    // === Cleanup Task ===
    
    public void cleanupExpired() {
        List<UUID> expiredTrades = new ArrayList<>();
        List<UUID> expiredRequests = new ArrayList<>();
        
        // Clean expired trades
        for (Trade trade : activeTrades.values()) {
            if (trade.isExpired()) {
                expiredTrades.add(trade.getTradeId());
            }
        }
        
        for (UUID tradeId : expiredTrades) {
            Trade trade = activeTrades.get(tradeId);
            if (trade != null) {
                cancelTradeInternal(trade, "Trade expired (30 minutes)");
            }
        }
        
        // Clean expired requests (5 minutes)
        for (TradeRequest request : pendingRequests.values()) {
            if (request.isExpired()) {
                expiredRequests.add(request.getRequesterId());
            }
        }
        
        for (UUID requesterId : expiredRequests) {
            pendingRequests.remove(requesterId);
        }
        
        if (!expiredTrades.isEmpty() || !expiredRequests.isEmpty()) {
            EnjoyTheTradingMod.LOGGER.info("Cleaned up {} expired trades and {} expired requests", expiredTrades.size(), expiredRequests.size());
        }
    }
    
    // Simple trade request data class
    private static class TradeRequest {
        private final UUID requesterId;
        private final UUID targetId;
        private final String requesterName;
        private final String targetName;
        private final long createdTime;
        
        public TradeRequest(UUID requesterId, UUID targetId, String requesterName, String targetName) {
            this.requesterId = requesterId;
            this.targetId = targetId;
            this.requesterName = requesterName;
            this.targetName = targetName;
            this.createdTime = System.currentTimeMillis();
        }
        
        public UUID getRequesterId() { return requesterId; }
        public UUID getTargetId() { return targetId; }
        public String getRequesterName() { return requesterName; }
        public String getTargetName() { return targetName; }
        public boolean isExpired() { return System.currentTimeMillis() - createdTime > 5 * 60 * 1000; } // 5 minutes
    }
}