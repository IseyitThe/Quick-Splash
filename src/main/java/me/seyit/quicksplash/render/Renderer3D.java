package me.seyit.quicksplash.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class Renderer3D {
    
    private static final Minecraft mc = Minecraft.getInstance();
    public static boolean RENDERING = false;
    public static List<BoxRender> BOXES = new ArrayList<>();
    public static List<BoxRender> OUTLINES = new ArrayList<>();
    public static List<LineRender> LINES = new ArrayList<>();
    
    public static void renderBox(PoseStack matrices, AABB box, Color color) {
        if (!RENDERING) return;
        BOXES.add(new BoxRender(box, color));
    }
    
    public static void renderBoxOutline(PoseStack matrices, AABB box, Color color) {
        if (!RENDERING) return;
        OUTLINES.add(new BoxRender(box, color));
    }
    
    public static void addLine(Vec3 from, Vec3 to, Color color) {
        if (!RENDERING) return;
        LINES.add(new LineRender(from, to, color));
    }
    
    public static void prepare() {
        BOXES = new ArrayList<>();
        OUTLINES = new ArrayList<>();
        LINES = new ArrayList<>();
        RENDERING = true;
    }
    
    public static void draw(PoseStack matrices, SubmitNodeCollector collector) {
        List<LineRender> lines = new ArrayList<>(LINES);
        List<BoxRender> outlines = new ArrayList<>(OUTLINES);
        RENDERING = false;

        if (lines.isEmpty() && outlines.isEmpty()) return;

        Vec3 camera = mc.gameRenderer.mainCamera().position();

        collector.submitCustomGeometry(matrices, RenderTypes.lines(), (pose, lineConsumer) -> {
            Matrix4f posMatrix = pose.pose();

            for (LineRender line : lines) {
                Vec3 from = line.from().subtract(camera);
                Vec3 to = line.to().subtract(camera);
                float r = line.color().getRed() / 255f;
                float g = line.color().getGreen() / 255f;
                float b = line.color().getBlue() / 255f;
                float a = line.color().getAlpha() / 255f;

                Vec3 dir = to.subtract(from).normalize();

                lineConsumer.addVertex(posMatrix, (float) from.x, (float) from.y, (float) from.z)
                        .setColor(r, g, b, a)
                        .setNormal((float) dir.x, (float) dir.y, (float) dir.z)
                        .setLineWidth(1.0f);
                lineConsumer.addVertex(posMatrix, (float) to.x, (float) to.y, (float) to.z)
                        .setColor(r, g, b, a)
                        .setNormal((float) dir.x, (float) dir.y, (float) dir.z)
                        .setLineWidth(1.0f);
            }

            for (BoxRender boxRender : outlines) {
                AABB box = boxRender.box().move(-camera.x, -camera.y, -camera.z);
                float r = boxRender.color().getRed() / 255f;
                float g = boxRender.color().getGreen() / 255f;
                float b = boxRender.color().getBlue() / 255f;
                float a = boxRender.color().getAlpha() / 255f;

                drawBoxOutline(lineConsumer, posMatrix, box, r, g, b, a);
            }
        });
    }
    
    private static void drawBoxOutline(VertexConsumer consumer, Matrix4f posMatrix, AABB box, float r, float g, float b, float a) {
        float minX = (float) box.minX, minY = (float) box.minY, minZ = (float) box.minZ;
        float maxX = (float) box.maxX, maxY = (float) box.maxY, maxZ = (float) box.maxZ;
        
        drawLine(consumer, posMatrix, minX, minY, minZ, maxX, minY, minZ, r, g, b, a);
        drawLine(consumer, posMatrix, maxX, minY, minZ, maxX, minY, maxZ, r, g, b, a);
        drawLine(consumer, posMatrix, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
        drawLine(consumer, posMatrix, minX, minY, maxZ, minX, minY, minZ, r, g, b, a);
        
        drawLine(consumer, posMatrix, minX, maxY, minZ, maxX, maxY, minZ, r, g, b, a);
        drawLine(consumer, posMatrix, maxX, maxY, minZ, maxX, maxY, maxZ, r, g, b, a);
        drawLine(consumer, posMatrix, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
        drawLine(consumer, posMatrix, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);
        
        drawLine(consumer, posMatrix, minX, minY, minZ, minX, maxY, minZ, r, g, b, a);
        drawLine(consumer, posMatrix, maxX, minY, minZ, maxX, maxY, minZ, r, g, b, a);
        drawLine(consumer, posMatrix, maxX, minY, maxZ, maxX, maxY, maxZ, r, g, b, a);
        drawLine(consumer, posMatrix, minX, minY, maxZ, minX, maxY, maxZ, r, g, b, a);
    }
    
    private static void drawLine(VertexConsumer consumer, Matrix4f posMatrix, 
            float x1, float y1, float z1, float x2, float y2, float z2, float r, float g, float b, float a) {
        float dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len == 0) len = 1;
        float nx = dx / len, ny = dy / len, nz = dz / len;
        
        consumer.addVertex(posMatrix, x1, y1, z1).setColor(r, g, b, a).setNormal(nx, ny, nz).setLineWidth(1.0f);
        consumer.addVertex(posMatrix, x2, y2, z2).setColor(r, g, b, a).setNormal(nx, ny, nz).setLineWidth(1.0f);
    }
    
    public record BoxRender(AABB box, Color color) {}
    public record LineRender(Vec3 from, Vec3 to, Color color) {}
    public record VertexCollection(Vertex... vertices) {}
    public record Vertex(Matrix4f matrix, float x, float y, float z, int color) {}
}
