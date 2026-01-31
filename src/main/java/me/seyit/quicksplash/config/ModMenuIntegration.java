package me.seyit.quicksplash.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ModMenuIntegration implements ModMenuApi {
    
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return this::createConfigScreen;
    }
    
    private Screen createConfigScreen(Screen parent) {
        Config config = Config.getInstance();
        
        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Text.literal("Quick Splash"))
                .setSavingRunnable(config::save);
        
        ConfigEntryBuilder entryBuilder = builder.entryBuilder();
        ConfigCategory general = builder.getOrCreateCategory(Text.literal("General"));
        
        general.addEntry(entryBuilder.startIntField(Text.literal("Throw Delay (ms)"), config.getThrowDelay())
                .setDefaultValue(150)
                .setMin(50)
                .setMax(1000)
                .setTooltip(Text.literal("Delay between each potion throw"))
                .setSaveConsumer(config::setThrowDelay)
                .build());
        
        general.addEntry(entryBuilder.startBooleanToggle(Text.literal("Auto Throw"), config.isAutoThrow())
                .setDefaultValue(true)
                .setTooltip(Text.literal("When enabled, automatically throws potions"), Text.literal("When disabled, only switches to potion slots"))
                .setSaveConsumer(config::setAutoThrow)
                .build());
        
        general.addEntry(entryBuilder.startBooleanToggle(Text.literal("Trajectory"), config.isTrajectory())
                .setDefaultValue(true)
                .setTooltip(Text.literal("Shows potion trajectory line"))
                .setSaveConsumer(config::setTrajectory)
                .build());
        
        return builder.build();
    }
}
