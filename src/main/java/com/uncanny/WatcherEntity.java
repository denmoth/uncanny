package com.uncanny;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

public class WatcherEntity extends PathfinderMob {
    private int tickTimer = 0;
    
    // ТАЙМЕР ЗАДЕРЖКИ УБИЙСТВА
    private int killCooldown = 0;
    
    private final Random random = new Random();

    public WatcherEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }
    
    // Метод для установки задержки (вызываем из ивента сундука)
    public void setKillCooldown(int ticks) {
        this.killCooldown = ticks;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D); 
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        this.setDeltaMovement(Vec3.ZERO);

        // Уменьшаем кулдаун
        if (killCooldown > 0) killCooldown--;

        Player player = this.level().getNearestPlayer(this, 100.0);
        
        if (player instanceof ServerPlayer serverPlayer) {
            double distance = this.distanceTo(player);
            tickTimer++;
            
            this.lookAt(player, 180, 180); // Всегда смотрим

            // Убиваем ТОЛЬКО если прошел кулдаун
            if (distance < 2.5 && killCooldown <= 0) {
                crashPlayer(serverPlayer);
                return;
            }

            // Логика перемещения (Сталкер)
            boolean isLooking = isPlayerLookingAtMe(serverPlayer);
            
            if (distance > 25.0) {
                if (tickTimer % 40 == 0) smartTeleport(serverPlayer, 15.0, 20.0);
            } 
            else if (isLooking && tickTimer % 60 == 0) {
                smartTeleport(serverPlayer, 15.0, 25.0);
            }
        }
    }

    private void smartTeleport(Player player, double minRange, double maxRange) {
        for (int i = 0; i < 10; i++) {
            double angle = Math.toRadians(random.nextDouble() * 360);
            double dist = minRange + random.nextDouble() * (maxRange - minRange);
            
            int x = (int) (player.getX() + Math.sin(angle) * dist);
            int z = (int) (player.getZ() + Math.cos(angle) * dist);
            int y = level().getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            if (player.getY() < 60) y = (int)player.getY();

            BlockPos target = new BlockPos(x, y, z);
            
            if (level().getBlockState(target.below()).isSolid() && 
                level().getBlockState(target).isAir() && 
                level().getBlockState(target.above()).isAir()) {
                
                this.teleportTo(x + 0.5, y, z + 0.5);
                this.lookAt(player, 180, 180);
                return;
            }
        }
    }

    private boolean isPlayerLookingAtMe(Player player) {
        Vec3 lookVec = player.getLookAngle().normalize();
        Vec3 directionToMob = this.position().subtract(player.position()).normalize();
        return lookVec.dot(directionToMob) > 0.5; 
    }

    private void crashPlayer(ServerPlayer player) {
        player.connection.disconnect(Component.literal("§4FATAL ERROR: 0xC0000005\n§cSystem Halted."));
        this.discard();
    }
}