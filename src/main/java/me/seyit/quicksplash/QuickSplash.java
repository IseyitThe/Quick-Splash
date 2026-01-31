package me.seyit.quicksplash;

import me.seyit.quicksplash.config.Config;
import me.seyit.quicksplash.feature.PotionThrower;
import me.seyit.quicksplash.render.TrajectoryRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class QuickSplash implements ClientModInitializer {
    
    private static KeyBinding throwKey;
    private static PotionThrower potionThrower;
    
    @Override
    public void onInitializeClient() {
        Config.getInstance();
        
        throwKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.quick_splash.throw",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                KeyBinding.Category.create(Identifier.of("quick_splash", "category"))
        ));
        
        potionThrower = new PotionThrower();
        
        TrajectoryRenderer.register();
        
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (throwKey.wasPressed()) {
                potionThrower.toggle();
            }
            potionThrower.tick();
        });
    }
}
