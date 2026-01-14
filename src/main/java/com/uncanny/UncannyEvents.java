package com.uncanny;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class UncannyEvents {
    // --- ПЕРЕМЕННЫЕ И ТАЙМЕРЫ ---
    private static int timer = 0;
    private static int crashDurationTimer = 0;
    public static int screamerTimer = 0; // Публичный для клиентского рендера

    private static int paranoiaFreq = 800; 
    private static final Random random = new Random();
    public static boolean isControlsInverted = false;
    
    // Кэш использованных имен для фейковых игроков
    private static final Set<String> usedNames = new HashSet<>();
    private static final String[] BASE_NAMES = {
        "x_Slayer_x", "CraftMine99", "AlexPro", "User_404", "Steve_Gaming",
        "RedStoneKing", "Builder01", "Pvp_Legend", "ShadowWalker", "MineCrafter_RU",
        "Dream_Fan123", "Notch_Real", "HerobrineHunter", "DiggyDiggy", "BlockBuster",
        "Survivalist", "ZombieEater", "CreeperHugger", "DiamondFinder", "NetherLord",
        "NullPtr", "JavaDev", "SpeedRunner", "Glitchless", "AnyPercent"
    };

    // Метод для настройки частоты через команды
    public static void setParanoiaFrequency(int value) {
        paranoiaFreq = value;
    }

    // ==========================================
    //              ГЛАВНЫЕ ИВЕНТЫ
    // ==========================================

    // 1. ЛОВУШКА ПРИ ОТКРЫТИИ СУНДУКА (В СТРУКТУРЕ)
    @SubscribeEvent
    public void onChestOpen(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof ServerPlayer player) {
            BlockState state = event.getLevel().getBlockState(event.getPos());
            
            // Если игрок открывает СУНДУК-ЛОВУШКУ
            if (state.is(Blocks.TRAPPED_CHEST)) {
                // А. Запускаем скример на весь экран
                triggerScreamer(player);
                
                // Б. Спавним Ватчера прямо за спиной (в 2 блоках)
                WatcherEntity watcher = ModRegistry.WATCHER.get().create(player.level());
                if (watcher != null) {
                    Vec3 look = player.getLookAngle();
                    // Вычисляем точку сзади: Позиция - ВекторВзгляда * 2
                    double x = player.getX() - look.x * 2.0;
                    double z = player.getZ() - look.z * 2.0;
                    watcher.moveTo(x, player.getY(), z, 0, 0);
                    
                    // ВАЖНО: Даем 5 секунд (100 тиков) перед тем как он сможет убить
                    // (Метод setKillCooldown должен быть в WatcherEntity)
                    watcher.setKillCooldown(100);
                    
                    player.level().addFreshEntity(watcher);
                }

                // В. Жуткое сообщение
                player.sendSystemMessage(Component.literal("§4§lDON'T TOUCH IT."));
            }
        }
    }

    // 2. ЛАГ БЛОКОВ (ПРИЗРАЧНЫЕ БЛОКИ)
    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        // Работает только если активен Глобальный Сбой
        if (!event.getLevel().isClientSide() && UncannyMod.isGlobalGlitchActive) {
            // 30% шанс, что блок не выпадет и вернется на место (Лаг)
            if (random.nextInt(3) == 0) {
                event.setCanceled(true); 
                if (event.getPlayer() instanceof ServerPlayer player) {
                    // Проигрываем звук ломания, чтобы обмануть игрока
                    player.level().playSound(null, event.getPos(), SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
                }
            }
        }
    }

    // 3. ГЛАВНЫЙ ЦИКЛ (ТИК ИГРОКА)
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        // Таймер скримера тикает всегда (чтобы картинка исчезла на клиенте)
        if (screamerTimer > 0) screamerTimer--;

        if (event.phase == TickEvent.Phase.END && !event.player.level().isClientSide) {
            ServerPlayer player = (ServerPlayer) event.player;
            Level level = player.level();
            timer++;

            // --- A. ПРОВЕРКА GRACE PERIOD (Мирное время) ---
            long worldTime = level.getGameTime();
            long graceTicks = UncannyConfig.GRACE_PERIOD_MINUTES.get() * 1200L; // минут * секунды * тики
            
            // Если время еще не пришло, и мы не активировали краш вручную -> Выход
            if (worldTime < graceTicks && !UncannyMod.isGlobalGlitchActive) {
                return; 
            }

            // --- B. ОБНОВЛЕНИЕ ТЕКУЩИХ СОБЫТИЙ ---
            tickGhostPlayers(player); // Удаляем ники, если на них смотрят

            if (mobStareTimer > 0) { // Если мобы должны смотреть
                mobStareTimer--;
                updateMobStare(player);
            }

            // --- C. ЛОГИКА ГЛОБАЛЬНОГО СБОЯ (CRASH) ---
            if (UncannyMod.isGlobalGlitchActive) {
                crashDurationTimer++;
                
                // Стробоскоп времени (День <-> Ночь быстро меняются)
                if (timer % 10 == 0) { 
                     long flashTime = (timer % 20 == 0) ? 6000 : 18000;
                     player.serverLevel().setDayTime(flashTime);
                }
                
                // Автоматическое выключение краша по таймеру из конфига
                int maxDurationTicks = UncannyConfig.CRASH_DURATION_SECONDS.get() * 20;
                if (crashDurationTimer > maxDurationTicks) {
                    stopCrash(player);
                }
            }

            // --- D. РАНДОМНЫЕ СОБЫТИЯ (Каждую секунду) ---
            if (timer % 20 == 0) {
                int chance = random.nextInt(paranoiaFreq); 

                // Проверяем конфиг перед запуском события
                if (chance == 0 && UncannyConfig.ENABLE_TORCH_BREAK.get()) breakNearbyTorch(player);
                if (chance == 1 && UncannyConfig.ENABLE_FAKE_PLAYERS.get()) fakePlayerJoin(player);
                if (chance == 2) startMobStare(player);
                if (chance == 3) forceHandSwap(player);
                if (chance == 4) playRealisticAmbience(player);
                if (chance == 5) forceWhisper(player);
                
                if (chance == 6 && UncannyConfig.ENABLE_JUMPSCARES.get()) triggerScreamer(player);
            }

            // --- E. СПАВН ВАТЧЕРА (Раз в 5 секунд проверка) ---
            if (timer % 100 == 0) {
                trySpawnWatcher(level, player);
            }
        }
    }

    // ==========================================
    //           ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ
    // ==========================================

    public static void stopCrash(ServerPlayer player) {
        UncannyMod.isGlobalGlitchActive = false;
        crashDurationTimer = 0;
        isControlsInverted = false; // Возвращаем управление
        
        // Звук выключения системы
        player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.MASTER, 1.0f, 0.5f);
        player.sendSystemMessage(Component.literal("§a[SYSTEM] Reboot successful."));
    }

    public static void triggerScreamer(ServerPlayer player) {
        if (!UncannyConfig.ENABLE_JUMPSCARES.get()) return;
        screamerTimer = 40; // 2 секунды картинки на экране
        
        // Громкие звуки (Эндермен + Гаст)
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_SCREAM, SoundSource.HOSTILE, 2.0f, 0.5f);
        player.level().playSound(null, player.blockPosition(), SoundEvents.GHAST_SCREAM, SoundSource.HOSTILE, 2.0f, 1.5f);
        
        // Эффекты: Слепота и замедление
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 255, false, false));
    }

    // 1. Умное ломание факелов
    public static void breakNearbyTorch(ServerPlayer player) {
        BlockPos center = player.blockPosition();
        List<BlockPos> torches = new ArrayList<>();
        int radius = 10;

        // Ищем все факелы вокруг
        for (int x = -radius; x <= radius; x++) {
            for (int y = -3; y <= 5; y++) {
                for (int z = -radius; z <= radius; z++) {
                    BlockPos pos = center.offset(x, y, z);
                    BlockState state = player.level().getBlockState(pos);
                    if (state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH)) {
                        torches.add(pos);
                    }
                }
            }
        }

        // Если нашли - ломаем один случайный
        if (!torches.isEmpty()) {
            BlockPos target = torches.get(random.nextInt(torches.size()));
            player.level().destroyBlock(target, true); // true = выпадает предмет
            player.level().playSound(null, target, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0f, 1.0f);
        }
    }

    // 2. Фейковый вход игрока
    public static void fakePlayerJoin(ServerPlayer player) {
        List<? extends String> names = UncannyConfig.CUSTOM_NAMES.get();
        if (names.isEmpty()) return;
        
        String name = names.get(random.nextInt(names.size()));
        
        // Не пускаем одного и того же дважды подряд
        if (usedNames.contains(name) && usedNames.size() < names.size()) {
            return; 
        }
        usedNames.add(name);

        player.sendSystemMessage(Component.literal("§e" + name + " joined the game"));
        
        // Спавним невидимую стойку с ником
        double angle = Math.toRadians(random.nextDouble() * 360);
        double dist = 20 + random.nextDouble() * 10; 
        int x = (int) (player.getX() + Math.sin(angle) * dist);
        int z = (int) (player.getZ() + Math.cos(angle) * dist);
        int y = player.level().getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        if (player.getY() < 60) y = (int)player.getY();

        ArmorStand ghost = new ArmorStand(EntityType.ARMOR_STAND, player.level());
        ghost.setPos(x + 0.5, y, z + 0.5);
        ghost.setCustomName(Component.literal(name));
        ghost.setCustomNameVisible(true); // Видно сквозь стены
        ghost.setInvisible(true); 
        ghost.setNoGravity(true);
        ghost.addTag("GhostPlayer");
        
        player.level().addFreshEntity(ghost);
    }

    // 3. Шепот (Чат)
    public static void forceWhisper(ServerPlayer player) {
        List<? extends String> msgs = UncannyConfig.CUSTOM_MESSAGES.get();
        if (msgs.isEmpty()) return;
        String msg = msgs.get(random.nextInt(msgs.size()));
        player.sendSystemMessage(Component.literal("§7§o" + msg));
    }

    // 4. Логика исчезновения ников (при взгляде)
    private void tickGhostPlayers(ServerPlayer player) {
        List<ArmorStand> ghosts = player.level().getEntitiesOfClass(ArmorStand.class, 
            player.getBoundingBox().inflate(50), e -> e.getTags().contains("GhostPlayer"));

        for (ArmorStand ghost : ghosts) {
            Vec3 look = player.getLookAngle().normalize();
            Vec3 toGhost = ghost.position().subtract(player.position()).normalize();
            double dot = look.dot(toGhost);

            // Если игрок посмотрел в сторону ника (> 0.3) ИЛИ подошел слишком близко -> Удаляем
            if (dot > 0.3 || player.distanceTo(ghost) < 10.0) {
                ghost.discard(); 
            }
        }
    }

    // 5. Смена предмета в руке
    public static void forceHandSwap(ServerPlayer player) {
        Inventory inv = player.getInventory();
        int handSlot = inv.selected;
        int randomSlot = random.nextInt(36);
        if (randomSlot == handSlot) randomSlot = (randomSlot + 1) % 36;
        
        ItemStack handItem = inv.getItem(handSlot);
        ItemStack otherItem = inv.getItem(randomSlot);

        inv.setItem(handSlot, otherItem);
        inv.setItem(randomSlot, handItem);
        player.inventoryMenu.sendAllDataToRemote();
    }
    
    // 6. Взгляд мобов (Коллективный разум)
    private static int mobStareTimer = 0;
    
    public static void startMobStare(ServerPlayer player) {
        mobStareTimer = 80; // 4 секунды
        player.level().playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.AMBIENT, 1.0f, 0.5f);
    }

    private void updateMobStare(ServerPlayer player) {
        List<Mob> mobs = player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(20));
        for (Mob mob : mobs) {
            mob.getNavigation().stop();
            // Математический поворот головы к игроку
            double d0 = player.getX() - mob.getX();
            double d2 = player.getZ() - mob.getZ();
            float f = (float)(Math.atan2(d2, d0) * (180D / Math.PI)) - 90.0F;
            mob.setYRot(f);
            mob.setYHeadRot(f);
            mob.setXRot(0);
        }
    }

    // 7. Реалистичные звуки
    public static void playRealisticAmbience(ServerPlayer player) {
        int type = random.nextInt(4);
        switch (type) {
            case 0: player.level().playSound(null, player.blockPosition(), SoundEvents.WOOD_STEP, SoundSource.PLAYERS, 0.7f, 1.0f); break;
            case 1: player.level().playSound(null, player.blockPosition(), SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 0.4f, 0.9f); break;
            case 2: player.level().playSound(null, player.blockPosition(), SoundEvents.GRASS_STEP, SoundSource.PLAYERS, 0.8f, 1.0f); break;
            case 3: player.level().playSound(null, player.blockPosition(), SoundEvents.LAVA_POP, SoundSource.AMBIENT, 1.0f, 1.0f); break;
        }
    }

    // 8. Спавн Ватчера (Периодический)
    private static void trySpawnWatcher(Level level, ServerPlayer player) {
        if (level.isDay() || random.nextInt(15) != 0) return;
        double angle = Math.toRadians(random.nextDouble() * 360);
        double dist = 25;
        int x = (int) (player.getX() + Math.sin(angle) * dist);
        int z = (int) (player.getZ() + Math.cos(angle) * dist);
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        BlockPos pos = new BlockPos(x, y, z);

        if (!level.getBlockState(pos.below()).isAir() && level.getBlockState(pos).isAir()) {
            WatcherEntity watcher = ModRegistry.WATCHER.get().create(level);
            if (watcher != null) {
                watcher.moveTo(x + 0.5, y, z + 0.5, 0, 0);
                level.addFreshEntity(watcher);
            }
        }
    }

    public static void forceSpawnWatcher(ServerPlayer player) {
        WatcherEntity watcher = ModRegistry.WATCHER.get().create(player.level());
        watcher.moveTo(player.getX() + 5, player.getY(), player.getZ(), 0, 0);
        player.level().addFreshEntity(watcher);
    }

    // ==========================================
    //       МЕТОДЫ ДЛЯ КОМАНД (ТЕСТЫ)
    // ==========================================
    
    public static void simulateLag(ServerPlayer player) {
         Vec3 pos = player.position();
         // Откидываем назад (Rubberbanding)
         double lagX = pos.x - (player.getDeltaMovement().x * 10);
         double lagZ = pos.z - (player.getDeltaMovement().z * 10);
         player.teleportTo(lagX, pos.y, lagZ);
         player.sendSystemMessage(Component.literal("§cMoved wrongly!"));
    }

    public static void forceJavaError(ServerPlayer player) {
         String[] logs = { "§cjava.lang.NullPointerException", "§cOpenGL Error: 1285", "§cConnection Lost" };
         player.sendSystemMessage(Component.literal(logs[random.nextInt(logs.length)]));
    }

    public static void forceHardFreeze(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 10));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, 60, 250));
        player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.MASTER, 0.5f, 2.0f);
    }
}