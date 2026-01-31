package me.seyit.quicksplash.feature;

import me.seyit.quicksplash.config.Config;
import me.seyit.quicksplash.util.PotionUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

import java.util.ArrayList;
import java.util.List;

public class PotionThrower {
    
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private boolean active = false;
    private final List<Integer> slots = new ArrayList<>();
    private int index = 0;
    private int originalSlot = -1;
    private long lastThrow = 0;
    private ItemStack lastHeldItem = null;
    private boolean wasUsingItem = false;
    private boolean firstThrow = true;
    
    public void toggle() {
        if (mc.player == null) return;
        
        if (active) {
            stop();
            showActionBar("§cDisabled");
        } else {
            start();
            if (active) {
                showActionBar("§aEnabled");
            }
        }
    }
    
    private void start() {
        if (mc.player == null) return;
        
        slots.clear();
        index = 0;
        originalSlot = mc.player.getInventory().getSelectedSlot();
        
        for (int i = 0; i < 9; i++) {
            if (PotionUtils.isInstantDamage2(mc.player.getInventory().getStack(i))) {
                slots.add(i);
            }
        }
        
        if (!slots.isEmpty()) {
            active = true;
            firstThrow = true;
            lastThrow = 0;
            lastHeldItem = null;
            wasUsingItem = false;
            switchToNextPotion();
        }
    }
    
    public void tick() {
        if (!active || mc.player == null) return;
        
        Config config = Config.getInstance();
        
        if (config.isAutoThrow()) {
            tickAutoThrow();
        } else {
            tickManualThrow();
        }
    }
    
    private void tickAutoThrow() {
        long currentTime = System.currentTimeMillis();
        
        if (!firstThrow && currentTime - lastThrow < Config.getInstance().getThrowDelay()) return;
        
        if (index < slots.size()) {
            mc.player.getInventory().setSelectedSlot(slots.get(index));
            if (mc.interactionManager != null) {
                mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
            }
            lastThrow = currentTime;
            firstThrow = false;
            index++;
        } else {
            stop();
            showActionBar("§cDisabled");
        }
    }
    
    private void tickManualThrow() {
        ItemStack currentItem = mc.player.getMainHandStack();
        boolean isUsingItem = mc.player.isUsingItem();
        
        boolean potionThrown = false;
        
        if (wasUsingItem && !isUsingItem && lastHeldItem != null && PotionUtils.isInstantDamage2(lastHeldItem)) {
            potionThrown = true;
        }
        
        if (lastHeldItem != null && !itemStacksEqual(lastHeldItem, currentItem) && PotionUtils.isInstantDamage2(lastHeldItem)) {
            potionThrown = true;
        }
        
        if (potionThrown) {
            index++;
            if (index < slots.size()) {
                long currentTime = System.currentTimeMillis();
                if (firstThrow || currentTime - lastThrow >= Config.getInstance().getThrowDelay()) {
                    switchToNextPotion();
                    lastThrow = currentTime;
                    firstThrow = false;
                }
            } else {
                stop();
                showActionBar("§cDisabled");
            }
        }
        
        lastHeldItem = currentItem.copy();
        wasUsingItem = isUsingItem;
    }
    
    private void switchToNextPotion() {
        if (index < slots.size() && mc.player != null) {
            mc.player.getInventory().setSelectedSlot(slots.get(index));
        }
    }
    
    private boolean itemStacksEqual(ItemStack a, ItemStack b) {
        if (a.isEmpty() && b.isEmpty()) return true;
        if (a.isEmpty() || b.isEmpty()) return false;
        return a.getItem() == b.getItem();
    }
    
    private void stop() {
        if (originalSlot != -1 && mc.player != null) {
            mc.player.getInventory().setSelectedSlot(originalSlot);
        }
        active = false;
        slots.clear();
        index = 0;
        originalSlot = -1;
        lastHeldItem = null;
        wasUsingItem = false;
        firstThrow = true;
    }
    
    private void showActionBar(String status) {
        if (mc.player != null) {
            mc.player.sendMessage(Text.literal("§7[§f§lQuick Splash§7] " + status), true);
        }
    }
    
    public boolean isActive() {
        return active;
    }
}
