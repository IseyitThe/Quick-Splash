package me.seyit.quicksplash.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ModMenuIntegration implements ModMenuApi {
    
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return this::createConfigScreen;
    }
    
    private Screen createConfigScreen(Screen parent) {
        Config config = Config.getInstance();
        
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.literal("Quick Splash"))
                .setSavingRunnable(config::save);
        
        ConfigEntryBuilder entryBuilder = builder.entryBuilder();
        ConfigCategory general = builder.getOrCreateCategory(Component.literal("General"));
        
        general.addEntry(entryBuilder.startIntField(Component.literal("Throw Delay (ms)"), config.getThrowDelay())
                .setDefaultValue(150)
                .setMin(50)
                .setMax(1000)
                .setTooltip(Component.literal("Delay between each potion throw"))
                .setSaveConsumer(config::setThrowDelay)
                .build());
        
        general.addEntry(entryBuilder.startBooleanToggle(Component.literal("Auto Throw"), config.isAutoThrow())
                .setDefaultValue(true)
                .setTooltip(Component.literal("When enabled, automatically throws potions"), Component.literal("When disabled, only switches to potion slots"))
                .setSaveConsumer(config::setAutoThrow)
                .build());
        
        general.addEntry(entryBuilder.startBooleanToggle(Component.literal("Trajectory"), config.isTrajectory())
                .setDefaultValue(true)
                .setTooltip(Component.literal("Shows potion trajectory line"))
                .setSaveConsumer(config::setTrajectory)
                .build());
        
        return builder.build();
    }
}
