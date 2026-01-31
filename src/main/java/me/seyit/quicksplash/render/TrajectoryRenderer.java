package me.seyit.quicksplash.render;

import com.mojang.blaze3d.systems.RenderSystem;
import me.seyit.quicksplash.config.Config;
import me.seyit.quicksplash.util.DamageCalculator;
import me.seyit.quicksplash.util.PotionUtils;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.LingeringPotionItem;
import net.minecraft.item.SplashPotionItem;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.awt.*;

public class TrajectoryRenderer {
    
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Color LINE_COLOR = new Color(255, 255, 255, 200);
    private static final Color HIT_OUTLINE_COLOR = new Color(255, 50, 50, 200);
    private static final Color KILL_OUTLINE_COLOR = new Color(50, 255, 50, 200);
    private static LivingEntity hitLivingEntity = null;
    
    public static void register() {
        WorldRenderEvents.LAST.register(TrajectoryRenderer::onRender);
    }
    
    private static void onRender(WorldRenderContext context) {
        if (mc.player == null || mc.world == null) return;
        if (!Config.getInstance().isTrajectory()) return;
        if (mc.options.hudHidden || !mc.options.getPerspective().isFirstPerson()) return;
        
        ItemStack mainHand = mc.player.getMainHandStack();
        if (!(mainHand.getItem() instanceof SplashPotionItem) && !(mainHand.getItem() instanceof LingeringPotionItem)) return;
        
        hitLivingEntity = null;
        
        MatrixStack matrices = context.matrixStack();
        Camera camera = context.camera();
        Vec3d cameraPos = camera.getPos();
        float tickDelta = context.tickDelta();
        
        float yaw = MathHelper.lerp(tickDelta, mc.player.prevYaw, mc.player.getYaw());
        float pitch = MathHelper.lerp(tickDelta, mc.player.prevPitch, mc.player.getPitch());
        
        Renderer3D.begin(matrices, cameraPos);
        project(yaw, pitch, tickDelta);
        Renderer3D.end();
        
        if (hitLivingEntity != null) {
            renderDamageInfo(matrices, hitLivingEntity, tickDelta);
        }
    }
    
    private static void project(float yaw, float pitch, float tickDelta) {
        double x = MathHelper.lerp(tickDelta, mc.player.prevX, mc.player.getX());
        double y = MathHelper.lerp(tickDelta, mc.player.prevY, mc.player.getY());
        double z = MathHelper.lerp(tickDelta, mc.player.prevZ, mc.player.getZ());
        
        y = y + mc.player.getEyeHeight(mc.player.getPose()) - 0.1;
        
        float yawRad = yaw * 0.017453292f;
        x = x - MathHelper.cos(yawRad) * 0.16f;
        z = z - MathHelper.sin(yawRad) * 0.16f;
        
        float pitchRad = pitch * 0.017453292f;
        float pitchOffsetRad = (pitch - 20) * 0.017453292f;
        
        double motionX = -MathHelper.sin(yawRad) * MathHelper.cos(pitchRad);
        double motionY = -MathHelper.sin(pitchOffsetRad);
        double motionZ = MathHelper.cos(yawRad) * MathHelper.cos(pitchRad);
        
        double length = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
        motionX = motionX / length * 0.5;
        motionY = motionY / length * 0.5;
        motionZ = motionZ / length * 0.5;
        
        if (!mc.player.isOnGround()) motionY += mc.player.getVelocity().getY();
        
        Vec3d lastPosition;
        boolean landed = false;
        HitResult result = null;
        Entity entity = null;
        
        while(!landed && y > -65) {
            lastPosition = new Vec3d(x, y, z);
            x += motionX;
            y += motionY;
            z += motionZ;
            
            if (mc.world.getBlockState(new BlockPos((int) x, (int) y, (int) z)).getBlock() == Blocks.WATER) {
                motionX *= 0.8;
                motionY *= 0.8;
                motionZ *= 0.8;
            } else {
                motionX *= 0.99;
                motionY *= 0.99;
                motionZ *= 0.99;
            }
            
            motionY -= 0.055f;
            
            Vec3d position = new Vec3d(x, y, z);
            
            Entity hitEntity = getHitEntity(new Box(x - 0.3, y - 0.3, z - 0.3, x + 0.3, y + 0.3, z + 0.3));
            HitResult possibleResult = mc.world.raycast(new RaycastContext(lastPosition, position, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, mc.player));
            
            if(hitEntity != null) {
                entity = hitEntity;
                landed = true;
            } else {
                if(possibleResult != null && possibleResult.getType() != HitResult.Type.MISS) {
                    result = possibleResult;
                    landed = true;
                }
            }
            
            Renderer3D.drawLine(lastPosition, position, LINE_COLOR);
        }
        
        if(result != null && result.getType() == HitResult.Type.BLOCK) {
            Box box = new Box(result.getPos().getX() - 0.15, result.getPos().getY() - 0.15, result.getPos().getZ() - 0.15, result.getPos().getX() + 0.15, result.getPos().getY() + 0.15, result.getPos().getZ() + 0.15);
            Renderer3D.drawBoxOutline(box, HIT_OUTLINE_COLOR);
        }
        
        if(entity != null) {
            Color outlineColor = HIT_OUTLINE_COLOR;
            
            if (entity instanceof LivingEntity living) {
                if (DamageCalculator.willKill(living)) {
                    outlineColor = KILL_OUTLINE_COLOR;
                }
                
                hitLivingEntity = living;
            }
            
            Box entityBox = getInterpolatedBox(entity, tickDelta);
            Renderer3D.drawBoxOutline(entityBox, outlineColor);
        }
    }
    
    private static Box getInterpolatedBox(Entity entity, float tickDelta) {
        double x = MathHelper.lerp(tickDelta, entity.prevX, entity.getX());
        double y = MathHelper.lerp(tickDelta, entity.prevY, entity.getY());
        double z = MathHelper.lerp(tickDelta, entity.prevZ, entity.getZ());
        float width = entity.getWidth() / 2.0f;
        float height = entity.getHeight();
        return new Box(x - width, y, z - width, x + width, y + height, z + width);
    }
    
    private static void renderDamageInfo(MatrixStack matrices, LivingEntity target, float tickDelta) {
        float damage = DamageCalculator.calculateHeartsDamage(target);
        float currentHearts = target.getHealth() / 2.0f;
        float remainingHearts = DamageCalculator.calculateHeartsRemaining(target);
        boolean willKill = DamageCalculator.willKill(target);
        
        String damageText;
        int color;
        
        if (willKill) {
            damageText = String.format("-%.1f❤ KILL!", damage);
            color = 0x55FF55;
        } else {
            damageText = String.format("-%.1f❤ (%.1f → %.1f)", damage, currentHearts, Math.max(0, remainingHearts));
            color = 0xFF5555;
        }
        
        double entityX = MathHelper.lerp(tickDelta, target.prevX, target.getX());
        double entityY = MathHelper.lerp(tickDelta, target.prevY, target.getY());
        double entityZ = MathHelper.lerp(tickDelta, target.prevZ, target.getZ());
        
        renderText(matrices, damageText, entityX, entityY + target.getHeight() + 0.5, entityZ, color);
    }
    
    private static void renderText(MatrixStack matrices, String text, double x, double y, double z, int color) {
        Vec3d camera = mc.gameRenderer.getCamera().getPos();
        double distance = Math.sqrt(camera.squaredDistanceTo(x, y, z));
        float scale = (float) (0.025 * Math.max(distance * 0.15, 1));
        
        matrices.push();
        matrices.translate(x - camera.x, y - camera.y, z - camera.z);
        matrices.multiply(mc.getEntityRenderDispatcher().getRotation());
        matrices.scale(-scale, -scale, scale);
        
        TextRenderer textRenderer = mc.textRenderer;
        float xOffset = -textRenderer.getWidth(text) / 2.0f;
        
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        
        textRenderer.draw(text, xOffset, 0, color, false, matrices.peek().getPositionMatrix(), immediate, TextRenderer.TextLayerType.SEE_THROUGH, 0x40000000, 0xF000F0);
        immediate.draw();
        
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        
        matrices.pop();
    }
    
    private static Entity getHitEntity(Box box) {
        for(Entity entity : mc.world.getEntities()) {
            if(entity == mc.player) continue;
            if(entity instanceof ArrowEntity) continue;
            if(entity instanceof net.minecraft.entity.ItemEntity) continue;
            if(entity instanceof net.minecraft.entity.ExperienceOrbEntity) continue;
            if(!(entity instanceof LivingEntity)) continue;
            if (entity.getBoundingBox().intersects(box)) return entity;
        }
        return null;
    }
}
