package me.seyit.quicksplash;

import me.seyit.quicksplash.config.Config;
import me.seyit.quicksplash.feature.PotionThrower;
import me.seyit.quicksplash.render.TrajectoryRenderer;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import org.lwjgl.glfw.GLFW;

public class QuickSplash implements ClientModInitializer {
    
    private static KeyMapping throwKey;
    private static PotionThrower potionThrower;
    
    @Override
    public void onInitializeClient() {
        Config.getInstance();
        
        throwKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.quick-splash.throw",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                Category.MISC
        ));
        
        potionThrower = new PotionThrower();
        
        TrajectoryRenderer.register();
        
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (throwKey.consumeClick()) {
                potionThrower.toggle();
            }
            potionThrower.tick();
        });
    }
}
