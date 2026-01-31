package me.seyit.quicksplash.render;

import me.seyit.quicksplash.config.Config;
import me.seyit.quicksplash.util.DamageCalculator;
import me.seyit.quicksplash.util.PotionUtils;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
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
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.awt.*;
import java.lang.reflect.Method;

public class TrajectoryRenderer {
    
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Color LINE_COLOR = new Color(255, 255, 255, 200);
    private static final Color HIT_FILL_COLOR = new Color(255, 50, 50, 100);
    private static final Color HIT_OUTLINE_COLOR = new Color(255, 50, 50, 200);
    private static final Color KILL_FILL_COLOR = new Color(50, 255, 50, 100);
    private static final Color KILL_OUTLINE_COLOR = new Color(50, 255, 50, 200);
    
    private static Method drawMethodVoid = null;
    private static Method drawMethodInt = null;
    private static boolean methodsInitialized = false;
    
    public static void register() {
    }
    
    public static void onWorldRender() {
        if (mc.player == null || mc.world == null) return;
        if (!Config.getInstance().isTrajectory()) return;
        if (mc.options.hudHidden || !mc.options.getPerspective().isFirstPerson()) return;
        
        ItemStack mainHand = mc.player.getMainHandStack();
        if (!PotionUtils.isInstantDamage2(mainHand)) return;
        if (!(mainHand.getItem() instanceof SplashPotionItem) && !(mainHand.getItem() instanceof LingeringPotionItem)) return;
        
        boolean prevBobView = mc.options.getBobView().getValue();
        mc.options.getBobView().setValue(false);
        
        float tickDelta = mc.getRenderTickCounter().getTickProgress(true);
        
        MatrixStack matrices = new MatrixStack();
        Camera camera = mc.gameRenderer.getCamera();
        matrices.multiply(camera.getRotation().conjugate(new Quaternionf()));
        
        Renderer3D.prepare();
        project(matrices, mainHand, mc.player.getYaw(), tickDelta);
        Renderer3D.draw(matrices, mc.getBufferBuilders().getEntityVertexConsumers());
        
        mc.options.getBobView().setValue(prevBobView);
    }
    
    private static void project(MatrixStack matrices, ItemStack stack, float yaw, float tickDelta) {
        double x = MathHelper.lerp(tickDelta, mc.player.lastX, mc.player.getX());
        double y = MathHelper.lerp(tickDelta, mc.player.lastY, mc.player.getY());
        double z = MathHelper.lerp(tickDelta, mc.player.lastZ, mc.player.getZ());
        
        y = y + mc.player.getEyeHeight(mc.player.getPose()) - 0.1000000014901161;
        
        x = x - MathHelper.cos(yaw / 180.0f * 3.1415927f) * 0.16f;
        z = z - MathHelper.sin(yaw / 180.0f * 3.1415927f) * 0.16f;
        
        float maxDistance = 0.4f;
        
        double motionX = -MathHelper.sin(yaw / 180.0f * 3.1415927f) * MathHelper.cos(mc.player.getPitch() / 180.0f * 3.1415927f) * maxDistance;
        double motionY = -MathHelper.sin((mc.player.getPitch() - 20) / 180.0f * 3.141593f) * maxDistance;
        double motionZ = MathHelper.cos(yaw / 180.0f * 3.1415927f) * MathHelper.cos(mc.player.getPitch() / 180.0f * 3.1415927f) * maxDistance;
        
        float distance = MathHelper.sqrt((float) (motionX * motionX + motionY * motionY + motionZ * motionZ));
        motionX /= distance;
        motionY /= distance;
        motionZ /= distance;
        
        float pow = 1.0f * 0.5f;
        motionX *= pow;
        motionY *= pow;
        motionZ *= pow;
        
        if (!mc.player.isOnGround()) motionY += mc.player.getVelocity().getY();
        
        Matrix4f matrix4f = matrices.peek().getPositionMatrix();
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
            
            Renderer3D.addLine(lastPosition, position, LINE_COLOR);
        }
        
        if(result != null && result.getType() == HitResult.Type.BLOCK) {
            Box box = new Box(result.getPos().getX() - 0.15, result.getPos().getY() - 0.15, result.getPos().getZ() - 0.15, result.getPos().getX() + 0.15, result.getPos().getY() + 0.15, result.getPos().getZ() + 0.15);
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
                
                renderDamageInfo(matrices, living);
            }
            
            Renderer3D.renderBox(matrices, entity.getBoundingBox(), fillColor);
            Renderer3D.renderBoxOutline(matrices, entity.getBoundingBox(), outlineColor);
        }
    }
    
    private static void renderDamageInfo(MatrixStack matrices, LivingEntity target) {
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
        
        Vec3d pos = target.getEntityPos().add(0, target.getHeight() + 0.5, 0);
        renderText(matrices, damageText, pos.x, pos.y, pos.z, color);
    }
    
    private static void renderText(MatrixStack matrices, String text, double x, double y, double z, int color) {
        Vec3d camera = mc.gameRenderer.getCamera().getCameraPos();
        double distance = Math.sqrt(camera.squaredDistanceTo(x, y, z));
        float scale = (float) (0.025 * Math.max(distance * 0.15, 1));
        
        matrices.push();
        matrices.translate(x - camera.x, y - camera.y, z - camera.z);
        matrices.multiply(mc.gameRenderer.getCamera().getRotation());
        matrices.scale(scale, -scale, scale);
        
        TextRenderer textRenderer = mc.textRenderer;
        float xOffset = -textRenderer.getWidth(text) / 2.0f;
        
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        
        invokeDrawMethod(textRenderer, text, xOffset, 0, color, true, matrices.peek().getPositionMatrix(), immediate, TextRenderer.TextLayerType.NORMAL, 0x40000000, 0xF000F0);
        immediate.draw();
        
        matrices.pop();
    }
    
    private static void initDrawMethods() {
        if (methodsInitialized) return;
        methodsInitialized = true;
        
        for (Method m : TextRenderer.class.getDeclaredMethods()) {
            if (m.getParameterCount() != 10) continue;
            
            Class<?>[] params = m.getParameterTypes();
            if (params[0] != String.class) continue;
            if (params[1] != float.class || params[2] != float.class) continue;
            if (params[3] != int.class) continue;
            if (params[4] != boolean.class) continue;
            if (params[5] != Matrix4f.class) continue;
            if (!VertexConsumerProvider.class.isAssignableFrom(params[6])) continue;
            if (params[8] != int.class || params[9] != int.class) continue;
            
            m.setAccessible(true);
            if (m.getReturnType() == void.class) {
                drawMethodVoid = m;
            } else if (m.getReturnType() == int.class) {
                drawMethodInt = m;
            }
        }
    }
    
    private static void invokeDrawMethod(TextRenderer textRenderer, String text, float x, float y, int color, boolean shadow, Matrix4f matrix, VertexConsumerProvider vertexConsumers, TextRenderer.TextLayerType layerType, int backgroundColor, int light) {
        initDrawMethods();
        
        try {
            if (drawMethodVoid != null) {
                drawMethodVoid.invoke(textRenderer, text, x, y, color, shadow, matrix, vertexConsumers, layerType, backgroundColor, light);
            } else if (drawMethodInt != null) {
                drawMethodInt.invoke(textRenderer, text, x, y, color, shadow, matrix, vertexConsumers, layerType, backgroundColor, light);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private static Entity getHitEntity(Box box) {
        for(Entity entity : mc.world.getEntities()) {
            if(entity == mc.player) continue;
            if(entity instanceof ArrowEntity) continue;
            if(entity instanceof ItemEntity) continue;
            if(entity instanceof ExperienceOrbEntity) continue;
            if(!(entity instanceof LivingEntity)) continue;
            if (entity.getBoundingBox().intersects(box)) return entity;
        }
        return null;
    }
}
