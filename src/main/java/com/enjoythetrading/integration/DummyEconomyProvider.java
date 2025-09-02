package com.enjoythetrading.integration;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Dummy economy provider for testing when no real economy mod is available
 * Gives everyone 1000 coins to test with
 */
public class DummyEconomyProvider implements EconomyIntegration.EconomyProvider {
    
    private static final Map<UUID, Integer> playerBalances = new HashMap<>();
    
    @Override
    public boolean isAvailable() {
        return true;
    }
    
    @Override
    public int getBalance(UUID playerId) {
        return playerBalances.getOrDefault(playerId, 1000); // Start with 1000 coins
    }
    
    @Override
    public boolean removeCoins(UUID playerId, int amount, String reason) {
        int currentBalance = getBalance(playerId);
        if (currentBalance >= amount) {
            playerBalances.put(playerId, currentBalance - amount);
            return true;
        }
        return false;
    }
    
    @Override
    public boolean addCoins(UUID playerId, int amount, String reason) {
        int currentBalance = getBalance(playerId);
        playerBalances.put(playerId, currentBalance + amount);
        return true;
    }
}