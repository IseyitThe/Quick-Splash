package me.seyit.quicksplash.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SplashPotionItem;
import net.minecraft.registry.Registries;

public class PotionUtils {
    
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    
    public static boolean isInstantDamage2(ItemStack stack) {
        return isSplashPotion(stack, StatusEffects.INSTANT_DAMAGE.value(), 1, 1);
    }
    
    public static boolean isSplashPotion(ItemStack stack, StatusEffect effect, int duration, int amplifier) {
        if (stack.isEmpty() || !(stack.getItem() instanceof SplashPotionItem)) return false;
        
        StatusEffectInstance instance = new StatusEffectInstance(Registries.STATUS_EFFECT.getEntry(effect), duration, amplifier);
        
        return stack.get(DataComponentTypes.POTION_CONTENTS).getEffects().toString().contains(instance.toString());
    }
}
