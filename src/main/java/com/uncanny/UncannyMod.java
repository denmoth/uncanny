package com.uncanny;

import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext; // ВАЖНО
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig; // ВАЖНО
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(UncannyMod.MODID)
public class UncannyMod {
    public static final String MODID = "uncanny";
    
    // Глобальный переключатель (для использования в ивентах)
    public static boolean isGlobalGlitchActive = false;

    @SuppressWarnings("deprecation")
    public UncannyMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // РЕГИСТРАЦИЯ КОНФИГА
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, UncannyConfig.SPEC, "uncanny-common.toml");

        ModRegistry.ITEMS.register(modEventBus);
        ModRegistry.ENTITIES.register(modEventBus);

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new UncannyEvents());
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        UncannyCommands.register(event.getDispatcher());
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModEventBusEvents {
        @SubscribeEvent
        public static void entityAttributeEvent(EntityAttributeCreationEvent event) {
            event.put(ModRegistry.WATCHER.get(), WatcherEntity.createAttributes().build());
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModRegistry.WATCHER.get(), WatcherRenderer::new);
        }
    }
}