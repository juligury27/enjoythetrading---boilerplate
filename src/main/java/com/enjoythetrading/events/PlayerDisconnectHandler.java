package com.enjoythetrading.events;

import com.enjoythetrading.EnjoyTheTradingMod;
import com.enjoythetrading.trading.TradeManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Handles player disconnections to clean up trades
 * Critical for preventing "ghost trades"
 */
@Mod.EventBusSubscriber(modid = EnjoyTheTradingMod.MODID)
public class PlayerDisconnectHandler {
    
    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Check if player was in a trade
            if (TradeManager.getInstance().isPlayerInTrade(player.getUUID())) {
                EnjoyTheTradingMod.LOGGER.info("Player {} disconnected while in trade - cleaning up", player.getName().getString());
                
                // Cancel their trade with proper cleanup
                TradeManager.getInstance().handlePlayerDisconnect(player);
            }
        }
    }
    
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        // Also handle respawn in case player dies during trade
        if (event.getEntity() instanceof ServerPlayer player) {
            if (TradeManager.getInstance().isPlayerInTrade(player.getUUID())) {
                EnjoyTheTradingMod.LOGGER.info("Player {} respawned while in trade - cleaning up", player.getName().getString());
                TradeManager.getInstance().handlePlayerDisconnect(player);
            }
        }
    }
}