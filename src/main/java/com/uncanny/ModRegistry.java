package com.uncanny;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem; // Важный импорт
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModRegistry {
        public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS,
                        UncannyMod.MODID);
        public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister
                        .create(ForgeRegistries.ENTITY_TYPES, UncannyMod.MODID);

        // 1. Предмет-активатор
        public static final RegistryObject<Item> CRASH_REPORT = ITEMS.register("crash_report",
                        () -> new ItemCrashReport());

        // 2. Моб
        public static final RegistryObject<EntityType<WatcherEntity>> WATCHER = ENTITIES.register("watcher",
                        () -> EntityType.Builder.of(WatcherEntity::new, MobCategory.MONSTER)
                                        .sized(0.6f, 1.9f)
                                        .build("watcher"));

        // 3. Яйцо призыва (Черное с красными точками)
        public static final RegistryObject<Item> WATCHER_EGG = ITEMS.register("watcher_spawn_egg",
                        () -> new ForgeSpawnEggItem(WATCHER, 0x000000, 0xFF0000, new Item.Properties()));
}