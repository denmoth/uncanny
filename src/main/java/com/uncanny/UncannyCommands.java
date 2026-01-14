package com.uncanny;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public class UncannyCommands {
    
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("uncanny")
            .requires(source -> source.hasPermission(2)) 
            
            // 1. СКРИМЕР (Тест)
            .then(Commands.literal("screamer")
                .executes(context -> {
                    UncannyEvents.triggerScreamer(context.getSource().getPlayerOrException());
                    return 1;
                }))

            // 2. НАСТРОЙКИ (Live Config)
            .then(Commands.literal("settings")
                .then(Commands.literal("enableScreamers")
                    .then(Commands.argument("enabled", BoolArgumentType.bool())
                        .executes(ctx -> updateConfig(ctx, UncannyConfig.ENABLE_JUMPSCARES, "Screamers"))))
                .then(Commands.literal("enableTorches")
                    .then(Commands.argument("enabled", BoolArgumentType.bool())
                        .executes(ctx -> updateConfig(ctx, UncannyConfig.ENABLE_TORCH_BREAK, "Torch Break"))))
                .then(Commands.literal("enableMobs")
                    .then(Commands.argument("enabled", BoolArgumentType.bool())
                        .executes(ctx -> updateConfig(ctx, UncannyConfig.ENABLE_MOB_GLITCH, "Mob Glitch"))))
            )

            // Остальные команды (Спавн, Частота, Структура, Краш)
            .then(Commands.literal("spawn_watcher").executes(ctx -> runEvent(ctx, UncannyEvents::forceSpawnWatcher)))
            .then(Commands.literal("frequency")
                .then(Commands.argument("value", IntegerArgumentType.integer(10, 10000))
                    .executes(context -> {
                        int val = IntegerArgumentType.getInteger(context, "value");
                        UncannyEvents.setParanoiaFrequency(val);
                        context.getSource().sendSuccess(() -> Component.literal("§c[SYSTEM] Updated"), true);
                        return 1;
                    })))
            .then(Commands.literal("structure").executes(ctx -> {
                 ItemCrashReport.generateObelisk(ctx.getSource().getPlayerOrException().level(), ctx.getSource().getPlayerOrException().blockPosition());
                 return 1;
            }))
            .then(Commands.literal("trigger_crash").executes(ctx -> {
                 UncannyMod.isGlobalGlitchActive = true;
                 return 1;
            }))
            
            // ТЕСТЫ
            .then(Commands.literal("test_swap").executes(ctx -> runEvent(ctx, UncannyEvents::forceHandSwap)))
            .then(Commands.literal("test_torch").executes(ctx -> runEvent(ctx, UncannyEvents::breakNearbyTorch)))
            .then(Commands.literal("test_stare").executes(ctx -> runEvent(ctx, UncannyEvents::startMobStare)))
            .then(Commands.literal("test_join").executes(ctx -> runEvent(ctx, UncannyEvents::fakePlayerJoin)))
            .then(Commands.literal("test_lag").executes(ctx -> runEvent(ctx, UncannyEvents::simulateLag)))
            .then(Commands.literal("test_msg").executes(ctx -> runEvent(ctx, UncannyEvents::forceJavaError)))
            .then(Commands.literal("test_freeze").executes(ctx -> runEvent(ctx, UncannyEvents::forceHardFreeze)))
        );
    }

    // Метод для обновления конфига
    private static int updateConfig(CommandContext<CommandSourceStack> ctx, net.minecraftforge.common.ForgeConfigSpec.BooleanValue config, String name) {
        boolean val = BoolArgumentType.getBool(ctx, "enabled");
        config.set(val);
        ctx.getSource().sendSuccess(() -> Component.literal("§a[CFG] " + name + " set to: " + val), true);
        return 1;
    }

    private static int runEvent(CommandContext<CommandSourceStack> context, java.util.function.Consumer<ServerPlayer> action) {
        try {
            ServerPlayer player = context.getSource().getPlayerOrException();
            action.accept(player);
            return 1;
        } catch (Exception e) { return 0; }
    }
}