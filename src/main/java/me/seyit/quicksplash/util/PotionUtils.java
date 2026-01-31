package me.seyit.quicksplash.util;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;

public class PotionUtils {
    
    public static boolean isInstantDamage2(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.getItem() != Items.SPLASH_POTION && stack.getItem() != Items.LINGERING_POTION) return false;
        
        PotionContentsComponent potionContents = stack.get(DataComponentTypes.POTION_CONTENTS);
        if (potionContents == null) return false;
        
        for (StatusEffectInstance effect : potionContents.getEffects()) {
            RegistryEntry<?> effectType = effect.getEffectType();
            if (effectType.equals(StatusEffects.INSTANT_DAMAGE) && effect.getAmplifier() >= 1) {
                return true;
            }
        }
        
        return false;
    }
}
