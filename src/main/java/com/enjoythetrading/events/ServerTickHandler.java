package com.enjoythetrading.events;

import com.enjoythetrading.EnjoyTheTradingMod;
import com.enjoythetrading.trading.TradeManager;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Handles periodic cleanup of expired trades and requests
 * Runs cleanup every 60 seconds to prevent memory leaks
 */
@Mod.EventBusSubscriber(modid = EnjoyTheTradingMod.MODID)
public class ServerTickHandler {
    
    private static int tickCounter = 0;
    private static final int CLEANUP_INTERVAL = 1200; // 60 seconds (20 ticks per second * 60)
    
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            tickCounter++;
            
            // Run cleanup every 60 seconds
            if (tickCounter >= CLEANUP_INTERVAL) {
                tickCounter = 0;
                
                try {
                    TradeManager.getInstance().cleanupExpired();
                } catch (Exception e) {
                    EnjoyTheTradingMod.LOGGER.error("Error during trade cleanup", e);
                }
            }
        }
    }
}