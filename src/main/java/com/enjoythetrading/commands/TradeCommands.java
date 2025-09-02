package com.enjoythetrading.commands;

import com.enjoythetrading.trading.TradeManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Simple command system for testing the trading system
 */
@Mod.EventBusSubscriber(modid = "enjoythetrading")
public class TradeCommands {
    
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        
        dispatcher.register(
            Commands.literal("etrade")
                .then(Commands.literal("request")
                    .then(Commands.argument("player", EntityArgument.player())
                        .executes(TradeCommands::sendTradeRequest)))
                .then(Commands.literal("accept")
                    .then(Commands.argument("player", StringArgumentType.string())
                        .executes(TradeCommands::acceptTradeRequest)))
                .then(Commands.literal("status")
                    .executes(TradeCommands::showTradeStatus))
                .then(Commands.literal("balance")
                    .executes(TradeCommands::showBalance))
                .then(Commands.literal("cancel")
                    .executes(TradeCommands::cancelTrade))
                .then(Commands.literal("leave") 
                    .executes(TradeCommands::cancelTrade))
                .then(Commands.literal("additem")
                    .then(Commands.argument("slot", IntegerArgumentType.integer(0, 3))
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 64))
                            .executes(TradeCommands::addItemToTrade))))
                .then(Commands.literal("removeitem")
                    .then(Commands.argument("slot", IntegerArgumentType.integer(0, 3))
                        .executes(TradeCommands::removeItemFromTrade)))
                .then(Commands.literal("setcoins")
                    .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                        .executes(TradeCommands::setCoinsInTrade)))
                .then(Commands.literal("ready")
                    .executes(TradeCommands::toggleReady))
                .then(Commands.literal("confirm")
                    .executes(TradeCommands::confirmTrade))
                .then(Commands.literal("info")
                    .executes(TradeCommands::showTradeInfo))
                .then(Commands.literal("setxp")
                    .requires(source -> source.hasPermission(2)) // Admin only
                    .then(Commands.argument("amount", IntegerArgumentType.integer(0, 1000))
                        .executes(TradeCommands::setTradeXP)))
        );
    }
    
    private static int sendTradeRequest(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer requester = context.getSource().getPlayerOrException();
            ServerPlayer target = EntityArgument.getPlayer(context, "player");
            
            TradeManager.getInstance().sendTradeRequest(requester, target);
            return 1;
            
        } catch (Exception e) {
            context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Failed to send trade request: " + e.getMessage()));
            return 0;
        }
    }
    
    private static int acceptTradeRequest(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer accepter = context.getSource().getPlayerOrException();
            String requesterName = StringArgumentType.getString(context, "player");
            
            TradeManager.getInstance().acceptTradeRequest(accepter, requesterName);
            return 1;
            
        } catch (Exception e) {
            context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Failed to accept trade request: " + e.getMessage()));
            return 0;
        }
    }
    
    private static int showTradeStatus(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            
            if (TradeManager.getInstance().isPlayerInTrade(player.getUUID())) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aYou are currently in a trade"));
            } else {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§eYou are not in a trade"));
            }
            
            return 1;
            
        } catch (Exception e) {
            context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Failed to check trade status: " + e.getMessage()));
            return 0;
        }
    }
    
    private static int showBalance(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            
            if (com.enjoythetrading.integration.EconomyIntegration.isEconomyAvailable()) {
                int balance = com.enjoythetrading.integration.EconomyIntegration.getPlayerBalance(player.getUUID());
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aYour balance: " + balance + " coins"));
            } else {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cEconomy system not available"));
            }
            
            return 1;
            
        } catch (Exception e) {
            context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Failed to check balance: " + e.getMessage()));
            return 0;
        }
    }
    
    private static int cancelTrade(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            
            if (TradeManager.getInstance().isPlayerInTrade(player.getUUID())) {
                TradeManager.getInstance().cancelTrade(player);
                return 1;
            } else {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§eYou are not in a trade"));
                return 0;
            }
            
        } catch (Exception e) {
            context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Failed to cancel trade: " + e.getMessage()));
            return 0;
        }
    }
    
    private static int addItemToTrade(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            int slot = IntegerArgumentType.getInteger(context, "slot");
            int count = IntegerArgumentType.getInteger(context, "count");
            
            if (!TradeManager.getInstance().isPlayerInTrade(player.getUUID())) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou are not in a trade!"));
                return 0;
            }
            
            // Get item from player's main hand
            ItemStack heldItem = player.getMainHandItem();
            if (heldItem.isEmpty()) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou must hold an item to add to trade!"));
                return 0;
            }
            
            if (count > heldItem.getCount()) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou don't have " + count + " of this item! (You have " + heldItem.getCount() + ")"));
                return 0;
            }
            
            // Create item stack for trade
            ItemStack tradeItem = heldItem.copy();
            tradeItem.setCount(count);
            
            // Use existing TradeManager method
            TradeManager.getInstance().setPlayerItem(player, slot, tradeItem);
            
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aAdded " + count + "x " + tradeItem.getDisplayName().getString() + " to slot " + slot));
            return 1;
            
        } catch (Exception e) {
            context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Failed to add item: " + e.getMessage()));
            return 0;
        }
    }
    
    private static int removeItemFromTrade(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            int slot = IntegerArgumentType.getInteger(context, "slot");
            
            if (!TradeManager.getInstance().isPlayerInTrade(player.getUUID())) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou are not in a trade!"));
                return 0;
            }
            
            // Remove item from trade slot (set to empty)
            TradeManager.getInstance().setPlayerItem(player, slot, ItemStack.EMPTY);
            
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aRemoved item from slot " + slot));
            return 1;
            
        } catch (Exception e) {
            context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Failed to remove item: " + e.getMessage()));
            return 0;
        }
    }
    
    private static int setCoinsInTrade(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            int amount = IntegerArgumentType.getInteger(context, "amount");
            
            if (!TradeManager.getInstance().isPlayerInTrade(player.getUUID())) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou are not in a trade!"));
                return 0;
            }
            
            // Use existing TradeManager method
            TradeManager.getInstance().setPlayerCoins(player, amount);
            
            if (amount == 0) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aRemoved coins from trade"));
            } else {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§aSet " + amount + " coins in trade"));
            }
            return 1;
            
        } catch (Exception e) {
            context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Failed to set coins: " + e.getMessage()));
            return 0;
        }
    }
    
    private static int toggleReady(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            
            if (!TradeManager.getInstance().isPlayerInTrade(player.getUUID())) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou are not in a trade!"));
                return 0;
            }
            
            // Use existing TradeManager method
            TradeManager.getInstance().togglePlayerReady(player);
            return 1;
            
        } catch (Exception e) {
            context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Failed to toggle ready: " + e.getMessage()));
            return 0;
        }
    }
    
    private static int confirmTrade(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            
            if (!TradeManager.getInstance().isPlayerInTrade(player.getUUID())) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou are not in a trade!"));
                return 0;
            }
            
            // Use existing TradeManager method
            TradeManager.getInstance().executeTrade(player);
            return 1;
            
        } catch (Exception e) {
            context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Failed to confirm trade: " + e.getMessage()));
            return 0;
        }
    }
    
    private static int showTradeInfo(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            
            if (!TradeManager.getInstance().isPlayerInTrade(player.getUUID())) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou are not in a trade!"));
                return 0;
            }
            
            // Get detailed trade info
            String tradeInfo = TradeManager.getInstance().getTradeInfo(player);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(tradeInfo));
            
            return 1;
            
        } catch (Exception e) {
            context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Failed to show trade info: " + e.getMessage()));
            return 0;
        }
    }
    
    private static int setTradeXP(CommandContext<CommandSourceStack> context) {
        try {
            int amount = IntegerArgumentType.getInteger(context, "amount");
            
            // Set the XP reward
            com.enjoythetrading.config.TradeConfig.setTradeXPReward(amount);
            
            // Notify all ops
            context.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                "§aTrade XP reward set to " + amount + " experience points"), true);
            
            return 1;
            
        } catch (Exception e) {
            context.getSource().sendFailure(net.minecraft.network.chat.Component.literal("Failed to set trade XP: " + e.getMessage()));
            return 0;
        }
    }
}