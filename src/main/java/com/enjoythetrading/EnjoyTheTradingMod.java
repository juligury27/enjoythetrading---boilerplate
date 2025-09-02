package com.enjoythetrading;

import com.enjoythetrading.network.NetworkHandler;
import com.enjoythetrading.trading.TradeManager;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(EnjoyTheTradingMod.MODID)
public class EnjoyTheTradingMod {
    public static final String MODID = "enjoythetrading";
    public static final Logger LOGGER = LogUtils.getLogger();
    
    public EnjoyTheTradingMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        
        // Register the commonSetup method for mod loading
        modEventBus.addListener(this::commonSetup);
        
        // Register ourselves for server and other game events
        MinecraftForge.EVENT_BUS.register(this);
        
        LOGGER.info("EnjoyTheTrading mod initializing...");
    }
    
    private void commonSetup(final FMLCommonSetupEvent event) {
        // Initialize network handler
        NetworkHandler.register();
        
        LOGGER.info("EnjoyTheTrading mod setup complete!");
        LOGGER.info("Clean, reliable trading system ready.");
    }
    
    // Server starting event
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Initialize server-side components
        TradeManager.initialize();
        LOGGER.info("EnjoyTheTrading server components initialized");
    }
    
    // Mod events (for client-side setup if needed)
    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        // Client setup can go here if needed
    }
}