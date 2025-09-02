package com.enjoythetrading.client;

import com.enjoythetrading.EnjoyTheTradingMod;
import com.enjoythetrading.integration.EconomyIntegration;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;

/**
 * Client-side only handler for trade GUI operations
 * This class is only loaded on the client side to avoid server loading issues
 */
public class ClientTradeHandler {
    
    public static void openTradeGui(UUID tradeId, String otherPlayerName, UUID initiatorId,
                                   List<ItemStack> initiatorItems, List<ItemStack> targetItems,
                                   int initiatorCoins, int targetCoins, 
                                   boolean initiatorReady, boolean targetReady) {
        try {
            var minecraft = Minecraft.getInstance();
            if (minecraft.player == null) return;
            
            boolean economyAvailable = EconomyIntegration.isEconomyAvailable();
            TradeScreen tradeScreen = new TradeScreen(tradeId, otherPlayerName, economyAvailable);
            
            // Determine if current player is initiator
            boolean isInitiator = minecraft.player.getUUID().equals(initiatorId);
            
            // Set up initial trade data
            List<ItemStack> yourItems, theirItems;
            int yourCoins, theirCoins;
            boolean yourReady, theirReady;
            
            if (isInitiator) {
                yourItems = initiatorItems;
                theirItems = targetItems;
                yourCoins = initiatorCoins;
                theirCoins = targetCoins;
                yourReady = initiatorReady;
                theirReady = targetReady;
            } else {
                yourItems = targetItems;
                theirItems = initiatorItems;
                yourCoins = targetCoins;
                theirCoins = initiatorCoins;
                yourReady = targetReady;
                theirReady = initiatorReady;
            }
            
            tradeScreen.updateTradeData(yourItems, theirItems, yourCoins, theirCoins, yourReady, theirReady, isInitiator);
            minecraft.setScreen(tradeScreen);
            
            EnjoyTheTradingMod.LOGGER.info("Opened trade GUI with {}", otherPlayerName);
        } catch (Exception e) {
            EnjoyTheTradingMod.LOGGER.error("Failed to open trade GUI", e);
        }
    }
    
    public static void updateTradeGui(UUID initiatorId, List<ItemStack> initiatorItems, List<ItemStack> targetItems,
                                     int initiatorCoins, int targetCoins, 
                                     boolean initiatorReady, boolean targetReady) {
        try {
            var minecraft = Minecraft.getInstance();
            if (minecraft.player == null || !(minecraft.screen instanceof TradeScreen tradeScreen)) return;
            
            // Determine if current player is initiator
            boolean isInitiator = minecraft.player.getUUID().equals(initiatorId);
            
            // Set up updated trade data
            List<ItemStack> yourItems, theirItems;
            int yourCoins, theirCoins;
            boolean yourReady, theirReady;
            
            if (isInitiator) {
                yourItems = initiatorItems;
                theirItems = targetItems;
                yourCoins = initiatorCoins;
                theirCoins = targetCoins;
                yourReady = initiatorReady;
                theirReady = targetReady;
            } else {
                yourItems = targetItems;
                theirItems = initiatorItems;
                yourCoins = targetCoins;
                theirCoins = initiatorCoins;
                yourReady = targetReady;
                theirReady = initiatorReady;
            }
            
            tradeScreen.updateTradeData(yourItems, theirItems, yourCoins, theirCoins, yourReady, theirReady, isInitiator);
            
            EnjoyTheTradingMod.LOGGER.debug("Updated trade GUI");
        } catch (Exception e) {
            EnjoyTheTradingMod.LOGGER.error("Failed to update trade GUI", e);
        }
    }
    
    public static void closeTradeGui() {
        try {
            var minecraft = Minecraft.getInstance();
            if (minecraft.screen instanceof TradeScreen) {
                minecraft.setScreen(null);
                EnjoyTheTradingMod.LOGGER.info("Closed trade GUI");
            }
        } catch (Exception e) {
            EnjoyTheTradingMod.LOGGER.error("Failed to close trade GUI", e);
        }
    }
}