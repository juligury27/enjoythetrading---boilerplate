package com.enjoythetrading.config;

import com.enjoythetrading.EnjoyTheTradingMod;

/**
 * Configuration for trade rewards and settings
 */
public class TradeConfig {
    
    private static int tradeXPReward = 5; // Default XP reward per trade
    
    /**
     * Get the XP reward for completing a trade
     */
    public static int getTradeXPReward() {
        return tradeXPReward;
    }
    
    /**
     * Set the XP reward for completing a trade
     * @param xp Amount of XP (0 or higher)
     */
    public static void setTradeXPReward(int xp) {
        if (xp < 0) {
            EnjoyTheTradingMod.LOGGER.warn("Attempted to set negative XP reward, setting to 0 instead");
            tradeXPReward = 0;
        } else {
            tradeXPReward = xp;
            EnjoyTheTradingMod.LOGGER.info("Trade XP reward set to: {}", xp);
        }
    }
}