package com.uncanny;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Random;

public class ItemCrashReport extends Item {
    public ItemCrashReport() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) {
            Random r = new Random();
            
            // 1. Генерируем координаты (50-150 блоков от игрока)
            int offsetX = (r.nextBoolean() ? 1 : -1) * (50 + r.nextInt(100));
            int offsetZ = (r.nextBoolean() ? 1 : -1) * (50 + r.nextInt(100));
            
            int targetX = (int) player.getX() + offsetX;
            int targetZ = (int) player.getZ() + offsetZ;
            int targetY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, targetX, targetZ);

            BlockPos center = new BlockPos(targetX, targetY, targetZ);
            
            // 2. Спавним Обелиск
            generateObelisk(level, center);

            // 3. Создаем Книгу
            ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
            CompoundTag nbt = new CompoundTag();
            nbt.putString("title", "ERROR_LOG.txt");
            nbt.putString("author", "SYSTEM");
            
            ListTag pages = new ListTag();
            
            // Текст сообщения
            String rawText = "§4CRITICAL ERROR\n\n" +
                             "§0Location found:\n" +
                             "X: " + targetX + "\n" +
                             "Y: " + targetY + "\n" +
                             "Z: " + targetZ + "\n\n" +
                             "§oDo not open the chest.";
            
            // ВАЖНОЕ ИСПРАВЛЕНИЕ: Конвертируем в JSON-строку
            // Minecraft книги требуют JSON, иначе они не читают переносы строк
            String jsonPage = Component.Serializer.toJson(Component.literal(rawText));
            
            pages.add(StringTag.valueOf(jsonPage));
            nbt.put("pages", pages);
            book.setTag(nbt);

            // 4. ЗАМЕНЯЕМ ПРЕДМЕТ В РУКЕ (Мгновенно)
            player.setItemInHand(hand, book);

            // Звук и сообщение
            level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.PLAYERS, 1f, 0.5f);
            player.displayClientMessage(Component.literal("§c[SYSTEM] Log file generated."), true);
            
            return InteractionResultHolder.success(book);
        }
        return super.use(level, player, hand);
    }

    public static void generateObelisk(Level level, BlockPos center) {
        Random random = new Random();
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        BlockState crying = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        
        // Фундамент
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                level.setBlock(center.offset(x, -1, z), bedrock, 3);
            }
        }
        // Столб
        for (int y = 0; y < 4; y++) {
            level.setBlock(center.above(y), crying, 3);
            if (random.nextBoolean()) { 
                BlockPos glitch = center.above(y).offset(random.nextInt(3)-1, 0, random.nextInt(3)-1);
                if (level.getBlockState(glitch).isAir()) level.setBlock(glitch, bedrock, 3);
            }
        }
        // Сундук
        level.setBlock(center.above(4), Blocks.TRAPPED_CHEST.defaultBlockState(), 3);
    }
}