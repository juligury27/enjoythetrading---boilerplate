package com.enjoythetrading.client;

import com.enjoythetrading.integration.EconomyIntegration;
import com.enjoythetrading.network.NetworkHandler;
import com.enjoythetrading.network.TradeActionPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Clean, professional trade GUI screen
 * Conditionally shows coin features based on economy availability
 */
public class TradeScreen extends Screen {
    
    private static final int GUI_WIDTH = 340;
    private static final int GUI_HEIGHT = 240;
    private static final int SLOT_SIZE = 18;
    private static final int SLOT_SPACING = 20;
    private static final int HOTBAR_SLOTS = 9;
    private static final int INVENTORY_ROWS = 3;
    
    // Trade data
    private UUID tradeId;
    private String otherPlayerName;
    private List<ItemStack> yourItems = new ArrayList<>(); 
    private List<ItemStack> theirItems = new ArrayList<>();
    private int yourCoins = 0;
    private int theirCoins = 0;
    private boolean yourReady = false;
    private boolean theirReady = false;
    private boolean isInitiator = false;
    
    // Selected inventory slot for trading
    private int selectedInventorySlot = -1;
    
    // GUI components
    private EditBox coinInput;
    private Button readyButton;
    private Button confirmButton;
    private Button cancelButton;
    
    // Economy availability
    private final boolean economyAvailable;
    
    public TradeScreen(UUID tradeId, String otherPlayerName, boolean economyAvailable) {
        super(Component.literal("Trading with " + otherPlayerName));
        this.tradeId = tradeId;
        this.otherPlayerName = otherPlayerName;
        this.economyAvailable = economyAvailable;
        
        // Initialize with empty slots
        for (int i = 0; i < 4; i++) {
            yourItems.add(ItemStack.EMPTY);
            theirItems.add(ItemStack.EMPTY);
        }
    }
    
    @Override
    protected void init() {
        super.init();
        
        int centerX = (width - GUI_WIDTH) / 2;
        int centerY = (height - GUI_HEIGHT) / 2;
        
        // Coin input (only if economy available)
        if (economyAvailable) {
            coinInput = new EditBox(font, centerX + 20, centerY + 120, 80, 20, Component.literal("Coins"));
            coinInput.setMaxLength(8);
            coinInput.setValue(String.valueOf(yourCoins));
            addRenderableWidget(coinInput);
        }
        
        // Ready button
        readyButton = Button.builder(
            Component.literal(yourReady ? "§aReady" : "§7Not Ready"),
            this::onReadyClick
        ).bounds(centerX + 250, centerY + 50, 70, 20).build();
        addRenderableWidget(readyButton);
        
        // Confirm button (only for initiator)
        confirmButton = Button.builder(
            Component.literal("§aConfirm"),
            this::onConfirmClick
        ).bounds(centerX + 250, centerY + 75, 70, 20).build();
        confirmButton.visible = false; // Will be shown when appropriate
        addRenderableWidget(confirmButton);
        
        // Cancel button
        cancelButton = Button.builder(
            Component.literal("§cCancel"),
            this::onCancelClick
        ).bounds(centerX + 250, centerY + 100, 70, 20).build();
        addRenderableWidget(cancelButton);
        
        updateButtonStates();
    }
    
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Dark semi-transparent background
        graphics.fill(0, 0, width, height, 0x80000000);
        
        int centerX = (width - GUI_WIDTH) / 2;
        int centerY = (height - GUI_HEIGHT) / 2;
        
        // Main GUI background
        graphics.fill(centerX, centerY, centerX + GUI_WIDTH, centerY + GUI_HEIGHT, 0xFF2D2D2D);
        graphics.fill(centerX + 2, centerY + 2, centerX + GUI_WIDTH - 2, centerY + GUI_HEIGHT - 2, 0xFF3F3F3F);
        
        // Title
        graphics.drawCenteredString(font, title, centerX + GUI_WIDTH / 2, centerY + 10, 0xFFFFFF);
        
        // Section headers
        graphics.drawString(font, "§aYour Items", centerX + 20, centerY + 35, 0xFFFFFF);
        graphics.drawString(font, "§c" + otherPlayerName + "'s Items", centerX + 180, centerY + 35, 0xFFFFFF);
        
        // Item slots
        renderItemSlots(graphics, centerX, centerY);
        
        // Coin display (only if economy available)
        if (economyAvailable) {
            graphics.drawString(font, "§eYour Coins:", centerX + 20, centerY + 105, 0xFFFFFF);
            graphics.drawString(font, "§e" + otherPlayerName + "'s Coins: " + theirCoins, centerX + 180, centerY + 105, 0xFFFFFF);
        }
        
        // Render hotbar inside the window
        renderHotbar(graphics, centerX, centerY);
        
        // Ready status
        String yourStatus = yourReady ? "§aReady" : "§7Not Ready";
        String theirStatus = theirReady ? "§aReady" : "§7Not Ready"; 
        graphics.drawString(font, "You: " + yourStatus, centerX + 20, centerY + 215, 0xFFFFFF);
        graphics.drawString(font, otherPlayerName + ": " + theirStatus, centerX + 180, centerY + 215, 0xFFFFFF);
        
        // Render tooltips for slots
        renderSlotTooltips(graphics, centerX, centerY, mouseX, mouseY);
        
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    
    private void renderItemSlots(GuiGraphics graphics, int centerX, int centerY) {
        // Your item slots (left side)
        for (int i = 0; i < 4; i++) {
            int slotX = centerX + 20 + (i % 2) * SLOT_SPACING;
            int slotY = centerY + 50 + (i / 2) * SLOT_SPACING;
            
            // Slot background
            graphics.fill(slotX - 1, slotY - 1, slotX + SLOT_SIZE + 1, slotY + SLOT_SIZE + 1, 0xFF8B8B8B);
            graphics.fill(slotX, slotY, slotX + SLOT_SIZE, slotY + SLOT_SIZE, 0xFF373737);
            
            // Item
            ItemStack item = yourItems.get(i);
            if (!item.isEmpty()) {
                graphics.renderItem(item, slotX + 1, slotY + 1);
                graphics.renderItemDecorations(font, item, slotX + 1, slotY + 1);
            }
        }
        
        // Their item slots (right side) 
        for (int i = 0; i < 4; i++) {
            int slotX = centerX + 180 + (i % 2) * SLOT_SPACING;
            int slotY = centerY + 50 + (i / 2) * SLOT_SPACING;
            
            // Slot background
            graphics.fill(slotX - 1, slotY - 1, slotX + SLOT_SIZE + 1, slotY + SLOT_SIZE + 1, 0xFF8B8B8B);
            graphics.fill(slotX, slotY, slotX + SLOT_SIZE, slotY + SLOT_SIZE, 0xFF373737);
            
            // Item
            ItemStack item = theirItems.get(i);
            if (!item.isEmpty()) {
                graphics.renderItem(item, slotX + 1, slotY + 1);
                graphics.renderItemDecorations(font, item, slotX + 1, slotY + 1);
            }
        }
    }
    
    private void renderHotbar(GuiGraphics graphics, int centerX, int centerY) {
        if (minecraft == null || minecraft.player == null) return;
        
        var inventory = minecraft.player.getInventory();
        
        // Separator line
        graphics.fill(centerX + 10, centerY + 135, centerX + GUI_WIDTH - 10, centerY + 136, 0xFF5A5A5A);
        
        // Title for hotbar
        graphics.drawString(font, "§7Select Item:", centerX + 20, centerY + 145, 0xAAAAAA);
        
        // Calculate centered position for hotbar
        int hotbarWidth = HOTBAR_SLOTS * SLOT_SIZE;
        int hotbarX = centerX + (GUI_WIDTH - hotbarWidth) / 2;
        int hotbarY = centerY + 160;
        
        // Render hotbar slots
        for (int i = 0; i < HOTBAR_SLOTS; i++) {
            int x = hotbarX + i * SLOT_SIZE;
            int y = hotbarY;
            
            // Draw slot background
            boolean isSelected = selectedInventorySlot == i;
            graphics.fill(x - 1, y - 1, x + SLOT_SIZE + 1, y + SLOT_SIZE + 1, isSelected ? 0xFFFFFF00 : 0xFF8B8B8B);
            graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, 0xFF373737);
            
            // Draw item
            ItemStack item = inventory.getItem(i);
            if (!item.isEmpty()) {
                graphics.renderItem(item, x + 1, y + 1);
                graphics.renderItemDecorations(font, item, x + 1, y + 1);
            }
            
            // Draw slot number
            graphics.drawString(font, String.valueOf(i + 1), x + 2, y - 8, 0xFF888888);
        }
        
        // Show selected item info
        if (selectedInventorySlot >= 0 && selectedInventorySlot < HOTBAR_SLOTS) {
            ItemStack selectedItem = inventory.getItem(selectedInventorySlot);
            if (!selectedItem.isEmpty()) {
                String text = "§eSelected: §f" + selectedItem.getDisplayName().getString();
                graphics.drawCenteredString(font, text, centerX + GUI_WIDTH / 2, centerY + 185, 0xFFFFFF);
                
                // Show available count
                int available = getMaxAddableAmount(selectedItem);
                graphics.drawCenteredString(font, "§7Available: " + available, centerX + GUI_WIDTH / 2, centerY + 195, 0xAAAAAA);
            }
        } else {
            graphics.drawCenteredString(font, "§7Click a hotbar item to select", centerX + GUI_WIDTH / 2, centerY + 185, 0xAAAAAA);
        }
    }
    
    private void renderSlotTooltips(GuiGraphics graphics, int centerX, int centerY, int mouseX, int mouseY) {
        if (minecraft == null || minecraft.player == null) return;
        
        // Check if mouse is over a slot and show tooltip
        for (int i = 0; i < 4; i++) {
            int slotX = centerX + 20 + (i % 2) * SLOT_SPACING;
            int slotY = centerY + 50 + (i / 2) * SLOT_SPACING;
            
            if (mouseX >= slotX && mouseX < slotX + SLOT_SIZE && 
                mouseY >= slotY && mouseY < slotY + SLOT_SIZE) {
                
                ItemStack currentItem = yourItems.get(i);
                var inventory = minecraft.player.getInventory();
                
                // Build tooltip
                List<String> tooltip = new ArrayList<>();
                
                if (!currentItem.isEmpty()) {
                    tooltip.add("§f" + currentItem.getDisplayName().getString() + " x" + currentItem.getCount());
                    tooltip.add("§7Right-click to remove half");
                    tooltip.add("§7Left-click to clear");
                } else if (selectedInventorySlot >= 0 && selectedInventorySlot < inventory.getContainerSize()) {
                    ItemStack selectedItem = inventory.getItem(selectedInventorySlot);
                    if (!selectedItem.isEmpty()) {
                        int available = getMaxAddableAmount(selectedItem);
                        if (available > 0) {
                            tooltip.add("§7Click to add: " + selectedItem.getDisplayName().getString());
                            tooltip.add("§7Available: " + available);
                        } else {
                            tooltip.add("§cNo more available");
                        }
                    }
                } else {
                    tooltip.add("§7Empty slot");
                    tooltip.add("§7Select an item from inventory first");
                }
                
                // Render tooltip
                if (!tooltip.isEmpty()) {
                    // Use the simpler single-line tooltip for now
                    String mainLine = tooltip.get(0);
                    graphics.renderTooltip(font, Component.literal(mainLine), mouseX, mouseY);
                }
                break;
            }
        }
    }
    
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (minecraft == null || minecraft.player == null) return super.mouseClicked(mouseX, mouseY, button);
        
        int centerX = (width - GUI_WIDTH) / 2;
        int centerY = (height - GUI_HEIGHT) / 2;
        
        // Handle trade slot clicks
        for (int i = 0; i < 4; i++) {
            int slotX = centerX + 20 + (i % 2) * SLOT_SPACING;
            int slotY = centerY + 50 + (i / 2) * SLOT_SPACING;
            
            if (mouseX >= slotX && mouseX < slotX + SLOT_SIZE && 
                mouseY >= slotY && mouseY < slotY + SLOT_SIZE) {
                handleTradeSlotClick(i, button);
                return true;
            }
        }
        
        // Handle hotbar clicks
        int hotbarWidth = HOTBAR_SLOTS * SLOT_SIZE;
        int hotbarX = centerX + (GUI_WIDTH - hotbarWidth) / 2;
        int hotbarY = centerY + 160;
        
        for (int i = 0; i < HOTBAR_SLOTS; i++) {
            int x = hotbarX + i * SLOT_SIZE;
            int y = hotbarY;
            
            if (mouseX >= x && mouseX < x + SLOT_SIZE && 
                mouseY >= y && mouseY < y + SLOT_SIZE) {
                handleHotbarClick(i, button);
                return true;
            }
        }
        
        return super.mouseClicked(mouseX, mouseY, button);
    }
    
    
    private void handleTradeSlotClick(int slot, int button) {
        if (minecraft == null || minecraft.player == null) return;
        
        ItemStack currentSlotItem = yourItems.get(slot);
        var inventory = minecraft.player.getInventory();
        
        if (button == 0) { // Left click
            if (selectedInventorySlot >= 0 && selectedInventorySlot < inventory.getContainerSize()) {
                // Add selected inventory item to trade slot
                ItemStack selectedItem = inventory.getItem(selectedInventorySlot);
                if (!selectedItem.isEmpty()) {
                    // Check if slot already has a different item
                    if (!currentSlotItem.isEmpty() && !ItemStack.isSameItemSameTags(currentSlotItem, selectedItem)) {
                        // Clear slot first
                        NetworkHandler.sendToServer(new TradeActionPacket(TradeActionPacket.Action.SET_ITEM, slot, ItemStack.EMPTY));
                        return;
                    }
                    
                    // Check if slot already has the same item
                    if (!currentSlotItem.isEmpty() && ItemStack.isSameItemSameTags(currentSlotItem, selectedItem)) {
                        return; // Don't add duplicates
                    }
                    
                    // Add item to slot
                    int maxAmount = getMaxAddableAmount(selectedItem);
                    if (maxAmount > 0) {
                        ItemStack toAdd = selectedItem.copy();
                        toAdd.setCount(Math.min(toAdd.getMaxStackSize(), maxAmount));
                        NetworkHandler.sendToServer(new TradeActionPacket(TradeActionPacket.Action.SET_ITEM, slot, toAdd));
                    }
                }
            } else if (!currentSlotItem.isEmpty()) {
                // Clear slot if no item selected
                NetworkHandler.sendToServer(new TradeActionPacket(TradeActionPacket.Action.SET_ITEM, slot, ItemStack.EMPTY));
            }
        } else if (button == 1) { // Right click
            if (selectedInventorySlot >= 0 && selectedInventorySlot < inventory.getContainerSize()) {
                // Add single item from selected inventory slot
                ItemStack selectedItem = inventory.getItem(selectedInventorySlot);
                if (!selectedItem.isEmpty() && currentSlotItem.isEmpty()) {
                    int maxAmount = getMaxAddableAmount(selectedItem);
                    if (maxAmount > 0) {
                        ItemStack toAdd = selectedItem.copy();
                        toAdd.setCount(1);
                        NetworkHandler.sendToServer(new TradeActionPacket(TradeActionPacket.Action.SET_ITEM, slot, toAdd));
                    }
                }
            } else if (!currentSlotItem.isEmpty()) {
                // Remove half of items
                int newCount = currentSlotItem.getCount() / 2;
                if (newCount > 0) {
                    ItemStack reduced = currentSlotItem.copy();
                    reduced.setCount(newCount);
                    NetworkHandler.sendToServer(new TradeActionPacket(TradeActionPacket.Action.SET_ITEM, slot, reduced));
                } else {
                    NetworkHandler.sendToServer(new TradeActionPacket(TradeActionPacket.Action.SET_ITEM, slot, ItemStack.EMPTY));
                }
            }
        }
    }
    
    private void handleHotbarClick(int slot, int button) {
        if (minecraft == null || minecraft.player == null) return;
        
        var inventory = minecraft.player.getInventory();
        if (slot >= 0 && slot < HOTBAR_SLOTS) {
            ItemStack clickedItem = inventory.getItem(slot);
            if (!clickedItem.isEmpty()) {
                // Select this hotbar slot
                selectedInventorySlot = slot;
            } else {
                // Clear selection if clicking empty slot
                selectedInventorySlot = -1;
            }
        }
    }
    
    
    private int getMaxAddableAmount(ItemStack item) {
        if (item.isEmpty() || minecraft == null || minecraft.player == null) return 0;
        
        // Count how many of this item the player actually has
        var inventory = minecraft.player.getInventory();
        int totalAvailable = 0;
        
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack invItem = inventory.getItem(i);
            if (ItemStack.isSameItemSameTags(invItem, item)) {
                totalAvailable += invItem.getCount();
            }
        }
        
        // Subtract items already in trade slots
        for (ItemStack tradeItem : yourItems) {
            if (!tradeItem.isEmpty() && ItemStack.isSameItemSameTags(tradeItem, item)) {
                totalAvailable -= tradeItem.getCount();
            }
        }
        
        return Math.max(0, totalAvailable);
    }
    
    private void onReadyClick(Button button) {
        NetworkHandler.sendToServer(new TradeActionPacket(TradeActionPacket.Action.TOGGLE_READY));
    }
    
    private void onConfirmClick(Button button) {
        if (yourReady && theirReady) {
            NetworkHandler.sendToServer(new TradeActionPacket(TradeActionPacket.Action.EXECUTE_TRADE));
        }
    }
    
    private void onCancelClick(Button button) {
        NetworkHandler.sendToServer(new TradeActionPacket(TradeActionPacket.Action.CANCEL_TRADE));
    }
    
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (economyAvailable && coinInput != null && coinInput.keyPressed(keyCode, scanCode, modifiers)) {
            // Update coins when enter is pressed
            if (keyCode == 257) { // Enter key
                updateCoinsFromInput();
            }
            return true;
        }
        
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    
    private void updateCoinsFromInput() {
        if (!economyAvailable || coinInput == null) return;
        
        try {
            int coins = Integer.parseInt(coinInput.getValue());
            if (coins >= 0) {
                NetworkHandler.sendToServer(new TradeActionPacket(TradeActionPacket.Action.SET_COINS, coins));
            }
        } catch (NumberFormatException e) {
            coinInput.setValue(String.valueOf(yourCoins)); // Reset to current value
        }
    }
    
    /**
     * Update the trade data from server packet
     */
    public void updateTradeData(List<ItemStack> yourItems, List<ItemStack> theirItems, 
                               int yourCoins, int theirCoins, boolean yourReady, boolean theirReady, boolean isInitiator) {
        this.yourItems = new ArrayList<>(yourItems);
        this.theirItems = new ArrayList<>(theirItems);
        this.yourCoins = yourCoins;
        this.theirCoins = theirCoins;
        this.yourReady = yourReady;
        this.theirReady = theirReady;
        this.isInitiator = isInitiator;
        
        if (economyAvailable && coinInput != null) {
            coinInput.setValue(String.valueOf(yourCoins));
        }
        
        updateButtonStates();
    }
    
    private void updateButtonStates() {
        if (readyButton != null) {
            readyButton.setMessage(Component.literal(yourReady ? "§aReady" : "§7Not Ready"));
        }
        
        if (confirmButton != null) {
            confirmButton.visible = isInitiator && yourReady && theirReady;
        }
    }
    
    @Override
    public boolean isPauseScreen() {
        return false;
    }
    
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        // Don't handle scrolling at all - let the game handle hotbar scrolling
        // Users can use buttons to adjust quantities instead
        return false;
    }
}