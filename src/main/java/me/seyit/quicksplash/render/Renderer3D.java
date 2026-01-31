package me.seyit.quicksplash.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.awt.*;

public class Renderer3D {
    
    private static MatrixStack matrixStack;
    private static Vec3d cameraPos;
    private static BufferBuilder buffer;
    private static Tessellator tessellator;
    
    public static void begin(MatrixStack matrices, Vec3d camera) {
        matrixStack = matrices;
        cameraPos = camera;
        
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        
        tessellator = Tessellator.getInstance();
        buffer = tessellator.getBuffer();
        buffer.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);
    }
    
    public static void end() {
        tessellator.draw();
        
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        
        matrixStack = null;
        cameraPos = null;
        buffer = null;
    }
    
    public static void drawLine(double x1, double y1, double z1, double x2, double y2, double z2, Color color) {
        if (buffer == null || matrixStack == null) return;
        
        Matrix4f matrix = matrixStack.peek().getPositionMatrix();
        
        float r = color.getRed() / 255.0f;
        float g = color.getGreen() / 255.0f;
        float b = color.getBlue() / 255.0f;
        float a = color.getAlpha() / 255.0f;
        
        buffer.vertex(matrix,
            (float) (x1 - cameraPos.x),
            (float) (y1 - cameraPos.y),
            (float) (z1 - cameraPos.z)
        ).color(r, g, b, a).next();
        
        buffer.vertex(matrix,
            (float) (x2 - cameraPos.x),
            (float) (y2 - cameraPos.y),
            (float) (z2 - cameraPos.z)
        ).color(r, g, b, a).next();
    }
    
    public static void drawLine(Vec3d start, Vec3d end, Color color) {
        drawLine(start.x, start.y, start.z, end.x, end.y, end.z, color);
    }
    
    public static void drawBoxOutline(Box box, Color color) {
        double minX = box.minX;
        double minY = box.minY;
        double minZ = box.minZ;
        double maxX = box.maxX;
        double maxY = box.maxY;
        double maxZ = box.maxZ;
        
        drawLine(minX, minY, minZ, maxX, minY, minZ, color);
        drawLine(maxX, minY, minZ, maxX, minY, maxZ, color);
        drawLine(maxX, minY, maxZ, minX, minY, maxZ, color);
        drawLine(minX, minY, maxZ, minX, minY, minZ, color);
        
        drawLine(minX, maxY, minZ, maxX, maxY, minZ, color);
        drawLine(maxX, maxY, minZ, maxX, maxY, maxZ, color);
        drawLine(maxX, maxY, maxZ, minX, maxY, maxZ, color);
        drawLine(minX, maxY, maxZ, minX, maxY, minZ, color);
        
        drawLine(minX, minY, minZ, minX, maxY, minZ, color);
        drawLine(maxX, minY, minZ, maxX, maxY, minZ, color);
        drawLine(maxX, minY, maxZ, maxX, maxY, maxZ, color);
        drawLine(minX, minY, maxZ, minX, maxY, maxZ, color);
    }
}
