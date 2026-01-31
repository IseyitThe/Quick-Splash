package me.seyit.quicksplash.util;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.MathHelper;

public class DamageCalculator {
    
    public static final float INSTANT_DAMAGE_2_BASE = 12.0f;
    
    public static float calculateDamage(LivingEntity target) {
        if (target == null) return INSTANT_DAMAGE_2_BASE;
        
        float damage = INSTANT_DAMAGE_2_BASE;
        
        damage = applyResistance(target, damage);
        damage = applyArmor(target, damage);
        damage = applyProtection(target, damage);
        
        return Math.max(0, damage);
    }
    
    public static float calculateHeartsRemaining(LivingEntity target) {
        if (target == null) return 0;
        
        float damage = calculateDamage(target);
        float currentHealth = target.getHealth();
        float remainingHealth = currentHealth - damage;
        
        return remainingHealth / 2.0f;
    }
    
    public static float calculateHeartsDamage(LivingEntity target) {
        return calculateDamage(target) / 2.0f;
    }
    
    public static boolean willKill(LivingEntity target) {
        if (target == null) return false;
        return calculateDamage(target) >= target.getHealth();
    }
    
    private static float applyResistance(LivingEntity target, float damage) {
        if (target.hasStatusEffect(StatusEffects.RESISTANCE)) {
            int level = target.getStatusEffect(StatusEffects.RESISTANCE).getAmplifier() + 1;
            float reduction = level * 0.2f;
            damage *= (1.0f - Math.min(reduction, 1.0f));
        }
        return damage;
    }
    
    private static float applyArmor(LivingEntity target, float damage) {
        float armor = (float) target.getArmor();
        float toughness = (float) target.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS);
        
        float f = 2.0f + toughness / 4.0f;
        float g = MathHelper.clamp(armor - damage / f, armor * 0.2f, 20.0f);
        float reduction = g / 25.0f;
        
        return damage * (1.0f - reduction);
    }
    
    private static float applyProtection(LivingEntity target, float damage) {
        int protectionLevel = 0;
        
        for (net.minecraft.entity.EquipmentSlot slot : net.minecraft.entity.EquipmentSlot.values()) {
            if (!slot.isArmorSlot()) continue;
            ItemStack armorStack = target.getEquippedStack(slot);
            if (armorStack.isEmpty()) continue;
            
            protectionLevel += getEnchantmentLevel(armorStack, Enchantments.PROTECTION);
            protectionLevel += getEnchantmentLevel(armorStack, Enchantments.BLAST_PROTECTION);
        }
        
        protectionLevel = Math.min(protectionLevel, 20);
        
        if (protectionLevel > 0) {
            float reduction = protectionLevel * 0.04f;
            damage *= (1.0f - reduction);
        }
        
        return damage;
    }
    
    private static int getEnchantmentLevel(ItemStack stack, RegistryKey<Enchantment> enchantmentKey) {
        if (stack.isEmpty()) return 0;
        
        for (RegistryEntry<Enchantment> entry : stack.getEnchantments().getEnchantments()) {
            if (entry.matchesKey(enchantmentKey)) {
                return stack.getEnchantments().getLevel(entry);
            }
        }
        return 0;
    }
    
    public static String formatDamageInfo(LivingEntity target) {
        if (target == null) return "";
        
        float damage = calculateHeartsDamage(target);
        float currentHearts = target.getHealth() / 2.0f;
        float remainingHearts = calculateHeartsRemaining(target);
        boolean lethal = willKill(target);
        
        if (lethal) {
            return String.format("§c%.1f❤ §7→ §4KILL", damage);
        } else {
            return String.format("§c%.1f❤ §7(%.1f → %.1f)", damage, currentHearts, Math.max(0, remainingHearts));
        }
    }
}
