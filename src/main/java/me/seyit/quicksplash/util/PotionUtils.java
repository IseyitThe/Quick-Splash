package me.seyit.quicksplash.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.PotionUtil;
import net.minecraft.registry.entry.RegistryEntry;

public class PotionUtils {
    
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    
    public static boolean isInstantDamage2(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.getItem() != Items.SPLASH_POTION) return false;
        
        for (StatusEffectInstance effect : PotionUtil.getPotionEffects(stack)) {
            if (effect.getEffectType().equals(StatusEffects.INSTANT_DAMAGE) && effect.getAmplifier() >= 1) {
                return true;
            }
        }
        return false;
    }
}
