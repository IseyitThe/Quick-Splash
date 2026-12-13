package me.seyit.quicksplash.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.seyit.quicksplash.config.Config;
import me.seyit.quicksplash.util.DamageCalculator;
import me.seyit.quicksplash.util.PotionUtils;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import java.awt.*;

public class TrajectoryRenderer {
    
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Color LINE_COLOR = new Color(255, 255, 255, 200);
    private static final Color HIT_FILL_COLOR = new Color(255, 50, 50, 100);
    private static final Color HIT_OUTLINE_COLOR = new Color(255, 50, 50, 200);
    private static final Color KILL_FILL_COLOR = new Color(50, 255, 50, 100);
    private static final Color KILL_OUTLINE_COLOR = new Color(50, 255, 50, 200);
    
    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(TrajectoryRenderer::onLevelRender);
    }
    
    public static void onLevelRender(LevelRenderContext context) {
        if (mc.player == null || mc.level == null) return;
        if (!Config.getInstance().isTrajectory()) return;
        if (mc.gui.hud.isHidden() || !mc.options.getCameraType().isFirstPerson()) return;
        if (context.poseStack() == null) return;
        
        ItemStack mainHand = mc.player.getMainHandItem();
        if (!PotionUtils.isInstantDamage2(mainHand)) return;
        if (!(mainHand.getItem() instanceof SplashPotionItem) && !(mainHand.getItem() instanceof LingeringPotionItem)) return;

        float tickDelta = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        PoseStack matrices = context.poseStack();
        SubmitNodeCollector collector = context.submitNodeCollector();
        
        Renderer3D.prepare();
        project(matrices, tickDelta, collector);
        Renderer3D.draw(matrices, collector);
    }
    
    private static void project(PoseStack matrices, float tickDelta, SubmitNodeCollector collector) {
        float yaw = mc.player.getViewYRot(tickDelta);
        float pitch = mc.player.getViewXRot(tickDelta);
        Vec3 eyePos = mc.player.getEyePosition(tickDelta);

        double x = eyePos.x;
        double y = eyePos.y - 0.1000000014901161;
        double z = eyePos.z;
        
        x = x - Mth.cos(yaw / 180.0f * 3.1415927f) * 0.16f;
        z = z - Mth.sin(yaw / 180.0f * 3.1415927f) * 0.16f;
        
        float maxDistance = 0.4f;
        
        double motionX = -Mth.sin(yaw / 180.0f * 3.1415927f) * Mth.cos(pitch / 180.0f * 3.1415927f) * maxDistance;
        double motionY = -Mth.sin((pitch - 20) / 180.0f * 3.141593f) * maxDistance;
        double motionZ = Mth.cos(yaw / 180.0f * 3.1415927f) * Mth.cos(pitch / 180.0f * 3.1415927f) * maxDistance;
        
        float distance = Mth.sqrt((float) (motionX * motionX + motionY * motionY + motionZ * motionZ));
        motionX /= distance;
        motionY /= distance;
        motionZ /= distance;
        
        float pow = 1.0f * 0.5f;
        motionX *= pow;
        motionY *= pow;
        motionZ *= pow;
        
        if (!mc.player.onGround()) motionY += mc.player.getDeltaMovement().y;

        Vec3 lastPosition;
        boolean landed = false;
        HitResult result = null;
        Entity entity = null;
        
        while(!landed && y > -65) {
            lastPosition = new Vec3(x, y, z);
            x += motionX;
            y += motionY;
            z += motionZ;
            
            if (mc.level.getBlockState(BlockPos.containing(x, y, z)).getBlock() == Blocks.WATER) {
                motionX *= 0.8;
                motionY *= 0.8;
                motionZ *= 0.8;
            } else {
                motionX *= 0.99;
                motionY *= 0.99;
                motionZ *= 0.99;
            }
            
            motionY -= 0.055f;
            
            Vec3 position = new Vec3(x, y, z);
            
            Entity hitEntity = getHitEntity(new AABB(x - 0.3, y - 0.3, z - 0.3, x + 0.3, y + 0.3, z + 0.3));
            HitResult possibleResult = mc.level.clip(new ClipContext(lastPosition, position, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, mc.player));
            
            if(hitEntity != null) {
                entity = hitEntity;
                landed = true;
            } else {
                if(possibleResult != null && possibleResult.getType() != HitResult.Type.MISS) {
                    result = possibleResult;
                    landed = true;
                }
            }
            
            Renderer3D.addLine(lastPosition, position, LINE_COLOR);
        }
        
        if(result != null && result.getType() == HitResult.Type.BLOCK) {
            Vec3 hitPos = result.getLocation();
            AABB box = new AABB(hitPos.x - 0.15, hitPos.y - 0.15, hitPos.z - 0.15, hitPos.x + 0.15, hitPos.y + 0.15, hitPos.z + 0.15);
            Renderer3D.renderBox(matrices, box, HIT_FILL_COLOR);
            Renderer3D.renderBoxOutline(matrices, box, HIT_OUTLINE_COLOR);
        }
        
        if(entity != null) {
            boolean willKill = false;
            Color fillColor = HIT_FILL_COLOR;
            Color outlineColor = HIT_OUTLINE_COLOR;
            
            if (entity instanceof LivingEntity living) {
                willKill = DamageCalculator.willKill(living);
                if (willKill) {
                    fillColor = KILL_FILL_COLOR;
                    outlineColor = KILL_OUTLINE_COLOR;
                }
                
                renderDamageInfo(matrices, living, collector);
            }
            
            Renderer3D.renderBox(matrices, entity.getBoundingBox(), fillColor);
            Renderer3D.renderBoxOutline(matrices, entity.getBoundingBox(), outlineColor);
        }
    }
    
    private static void renderDamageInfo(PoseStack matrices, LivingEntity target, SubmitNodeCollector collector) {
        float damage = DamageCalculator.calculateHeartsDamage(target);
        float currentHearts = target.getHealth() / 2.0f;
        float remainingHearts = DamageCalculator.calculateHeartsRemaining(target);
        boolean willKill = DamageCalculator.willKill(target);
        
        String damageText;
        int color;
        
        if (willKill) {
            damageText = String.format("-%.1f❤ KILL!", damage);
            color = 0xFF55FF55;
        } else {
            damageText = String.format("-%.1f❤ (%.1f → %.1f)", damage, currentHearts, Math.max(0, remainingHearts));
            color = 0xFFFF5555;
        }
        
        Vec3 pos = target.position().add(0, target.getBbHeight() + 0.5, 0);
        renderText(matrices, collector, damageText, pos.x, pos.y, pos.z, color);
    }
    
    private static void renderText(PoseStack matrices, SubmitNodeCollector collector, String text, double x, double y, double z, int color) {
        Vec3 camera = mc.gameRenderer.mainCamera().position();
        double distance = Math.sqrt(camera.distanceToSqr(x, y, z));
        float scale = (float) (0.025 * Math.max(distance * 0.15, 1));
        
        matrices.pushPose();
        matrices.translate(x - camera.x, y - camera.y, z - camera.z);
        matrices.mulPose(mc.gameRenderer.mainCamera().rotation());
        matrices.scale(scale, -scale, scale);
        
        Font textRenderer = mc.font;
        float xOffset = -textRenderer.width(text) / 2.0f;
        
        collector.submitText(matrices, xOffset, 0, Component.literal(text).getVisualOrderText(), true, Font.DisplayMode.NORMAL, 0xF000F0, color, 0x40000000, 0);
        
        matrices.popPose();
    }
    
    private static Entity getHitEntity(AABB box) {
        for (Entity entity : mc.level.entitiesForRendering()) {
            if(entity == mc.player) continue;
            if(entity instanceof Arrow) continue;
            if(entity instanceof ItemEntity) continue;
            if(entity instanceof ExperienceOrb) continue;
            if(!(entity instanceof LivingEntity)) continue;
            if (entity.getBoundingBox().intersects(box)) return entity;
        }
        return null;
    }
}
