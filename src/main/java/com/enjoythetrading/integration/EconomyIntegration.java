package com.enjoythetrading.integration;

import com.enjoythetrading.EnjoyTheTradingMod;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/**
 * Integration interface for economy systems
 * This class handles communication with external economy mods
 */
public class EconomyIntegration {
    
    private static EconomyProvider economyProvider;
    
    /**
     * Initialize economy integration
     * Attempts to detect and connect to available economy mods
     */
    public static void initialize() {
        // Try to detect your economy mod
        try {
            // Check if your economy mod is loaded
            Class.forName("com.example.examplemod.economy.EconomyData");
            economyProvider = new ExampleModEconomyProvider();
            EnjoyTheTradingMod.LOGGER.info("Connected to ExampleMod economy system");
        } catch (ClassNotFoundException e) {
            // For development/testing - use dummy provider
            String devProperty = System.getProperty("enjoythetrading.dev");
            EnjoyTheTradingMod.LOGGER.info("Development property value: {}", devProperty);
            
            if (devProperty != null) {
                economyProvider = new DummyEconomyProvider();
                EnjoyTheTradingMod.LOGGER.info("Using dummy economy provider for testing (everyone has 1000 coins)");
            } else {
                // Try alternative detection for development environment
                String userDir = System.getProperty("user.dir");
                if (userDir != null && userDir.contains("enjoythetrading")) {
                    economyProvider = new DummyEconomyProvider();
                    EnjoyTheTradingMod.LOGGER.info("Development environment detected - using dummy economy provider");
                } else {
                    // Fallback to no-economy mode
                    economyProvider = new NoEconomyProvider();
                    EnjoyTheTradingMod.LOGGER.info("No economy mod detected - coin trading disabled");
                }
            }
        }
    }
    
    /**
     * Check if economy integration is available
     */
    public static boolean isEconomyAvailable() {
        return economyProvider != null && economyProvider.isAvailable();
    }
    
    /**
     * Get player's coin balance
     */
    public static int getPlayerBalance(UUID playerId) {
        return economyProvider != null ? economyProvider.getBalance(playerId) : 0;
    }
    
    /**
     * Remove coins from player
     */
    public static boolean removeCoins(UUID playerId, int amount, String reason) {
        return economyProvider != null && economyProvider.removeCoins(playerId, amount, reason);
    }
    
    /**
     * Add coins to player
     */
    public static boolean addCoins(UUID playerId, int amount, String reason) {
        return economyProvider != null && economyProvider.addCoins(playerId, amount, reason);
    }
    
    // Interface for economy providers
    public interface EconomyProvider {
        boolean isAvailable();
        int getBalance(UUID playerId);
        boolean removeCoins(UUID playerId, int amount, String reason);
        boolean addCoins(UUID playerId, int amount, String reason);
    }
    
    // Implementation for your existing economy mod
    private static class ExampleModEconomyProvider implements EconomyProvider {
        @Override
        public boolean isAvailable() {
            return true;
        }
        
        @Override
        public int getBalance(UUID playerId) {
            try {
                // Use reflection to call your economy mod's methods
                Class<?> economyClass = Class.forName("com.example.examplemod.economy.EconomyData");
                Object economyInstance = economyClass.getMethod("get").invoke(null);
                return (Integer) economyClass.getMethod("getPlayerBalance", UUID.class)
                    .invoke(economyInstance, playerId);
            } catch (Exception e) {
                EnjoyTheTradingMod.LOGGER.error("Failed to get player balance", e);
                return 0;
            }
        }
        
        @Override
        public boolean removeCoins(UUID playerId, int amount, String reason) {
            try {
                Class<?> economyClass = Class.forName("com.example.examplemod.economy.EconomyData");
                Object economyInstance = economyClass.getMethod("get").invoke(null);
                return (Boolean) economyClass.getMethod("removeCoins", UUID.class, int.class, String.class, String.class)
                    .invoke(economyInstance, playerId, amount, "trade", reason);
            } catch (Exception e) {
                EnjoyTheTradingMod.LOGGER.error("Failed to remove coins", e);
                return false;
            }
        }
        
        @Override
        public boolean addCoins(UUID playerId, int amount, String reason) {
            try {
                Class<?> economyClass = Class.forName("com.example.examplemod.economy.EconomyData");
                Object economyInstance = economyClass.getMethod("get").invoke(null);
                return (Boolean) economyClass.getMethod("addCoins", UUID.class, int.class, String.class, String.class)
                    .invoke(economyInstance, playerId, amount, "trade", reason);
            } catch (Exception e) {
                EnjoyTheTradingMod.LOGGER.error("Failed to add coins", e);
                return false;
            }
        }
    }
    
    // Fallback when no economy mod is available
    private static class NoEconomyProvider implements EconomyProvider {
        @Override
        public boolean isAvailable() {
            return false;
        }
        
        @Override
        public int getBalance(UUID playerId) {
            return 0;
        }
        
        @Override
        public boolean removeCoins(UUID playerId, int amount, String reason) {
            return false;
        }
        
        @Override
        public boolean addCoins(UUID playerId, int amount, String reason) {
            return false;
        }
    }
}