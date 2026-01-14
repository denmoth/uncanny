package com.uncanny;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.Arrays;
import java.util.List;

public class UncannyConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue GRACE_PERIOD_MINUTES;
    public static final ForgeConfigSpec.IntValue CRASH_DURATION_SECONDS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_JUMPSCARES;
    public static final ForgeConfigSpec.BooleanValue ENABLE_FAKE_PLAYERS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_TORCH_BREAK;
    public static final ForgeConfigSpec.BooleanValue ENABLE_MOB_GLITCH;
    
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> CUSTOM_NAMES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> CUSTOM_MESSAGES;

    static {
        BUILDER.push("General Settings");
        
        GRACE_PERIOD_MINUTES = BUILDER.comment("Time in minutes before scary things start happening (0 to disable)")
                .defineInRange("gracePeriodMinutes", 20, 0, 1000);

        CRASH_DURATION_SECONDS = BUILDER.comment("How long the 'Global Crash' event lasts in seconds")
                .defineInRange("crashDuration", 5, 1, 60);

        ENABLE_JUMPSCARES = BUILDER.comment("Enable face-on-screen screamers")
                .define("enableScreamers", true);

        ENABLE_FAKE_PLAYERS = BUILDER.comment("Enable fake join messages and ghost players")
                .define("enableFakePlayers", true);
                
        ENABLE_TORCH_BREAK = BUILDER.comment("Enable torches breaking randomly")
                .define("enableTorchBreak", true);

        ENABLE_MOB_GLITCH = BUILDER.comment("Enable mobs rendering with wrong models/textures")
                .define("enableMobGlitch", true);

        BUILDER.pop();

        BUILDER.push("Customization");
        
        CUSTOM_NAMES = BUILDER.comment("List of fake player names")
                .defineList("fakePlayerNames", Arrays.asList(
                        "Alex_Pro", "Miner2025", "NullPtr", "GhostUser", "Herobrine_Real"
                ), entry -> true);

        CUSTOM_MESSAGES = BUILDER.comment("List of scary chat messages")
                .defineList("scaryMessages", Arrays.asList(
                        "run", "he is here", "look behind you", "corrupted chunk found"
                ), entry -> true);
        
        BUILDER.pop();
        
        SPEC = BUILDER.build();
    }
}