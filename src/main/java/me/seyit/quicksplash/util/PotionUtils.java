package me.seyit.quicksplash.util;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SplashPotionItem;

public class PotionUtils {
    
    public static boolean isInstantDamage2(ItemStack stack) {
        return isSplashPotion(stack, MobEffects.INSTANT_DAMAGE, 1);
    }
    
    public static boolean isSplashPotion(ItemStack stack, Holder<MobEffect> effect, int amplifier) {
        if (stack.isEmpty() || !(stack.getItem() instanceof SplashPotionItem)) return false;
        
        var contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) return false;
        
        for (MobEffectInstance inst : contents.getAllEffects()) {
            if (inst.is(effect) && inst.getAmplifier() == amplifier) {
                return true;
            }
        }
        
        return false;
    }
}
