package me.seyit.quicksplash.util;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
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
        try {
            if (target.hasStatusEffect(StatusEffects.RESISTANCE)) {
                int level = target.getStatusEffect(StatusEffects.RESISTANCE).getAmplifier() + 1;
                float reduction = level * 0.2f;
                damage *= (1.0f - Math.min(reduction, 1.0f));
            }
        } catch (Throwable ignored) {
        }
        return damage;
    }

    private static float applyArmor(LivingEntity target, float damage) {
        try {
            float armor = (float) target.getArmor();
            float toughness = (float) target.getAttributeValue(EntityAttributes.GENERIC_ARMOR_TOUGHNESS);

            float f = 2.0f + toughness / 4.0f;
            float g = MathHelper.clamp(armor - damage / f, armor * 0.2f, 20.0f);
            float reduction = g / 25.0f;

            return damage * (1.0f - reduction);
        } catch (Throwable ignored) {
            return damage;
        }
    }

    private static float applyProtection(LivingEntity target, float damage) {
        try {
            int protectionLevel = 0;

            for (ItemStack armorStack : target.getArmorItems()) {
                if (armorStack.isEmpty()) continue;

                protectionLevel += EnchantmentHelper.getLevel(Enchantments.PROTECTION, armorStack);
                protectionLevel += EnchantmentHelper.getLevel(Enchantments.BLAST_PROTECTION, armorStack);
            }

            protectionLevel = Math.min(protectionLevel, 20);

            if (protectionLevel > 0) {
                float reduction = protectionLevel * 0.04f;
                damage *= (1.0f - reduction);
            }
        } catch (Throwable ignored) {
        }

        return damage;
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
