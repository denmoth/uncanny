package com.uncanny;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
    private int killCooldown = 0;
    private int chatCooldown = 0;
    
    private final Random random = new Random();

    public WatcherEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }
    
    public void setKillCooldown(int ticks) {
        this.killCooldown = ticks;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D); 
    }

    public void sayCute(Player player) {
        if (chatCooldown > 0) return;
        chatCooldown = 40;
        Component msg = Component.literal("<Watcher> :3");
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.getServer().getPlayerList().broadcastSystemMessage(msg, false);
        } else if (player != null) {
            player.sendSystemMessage(msg);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.level().isClientSide && hand == InteractionHand.MAIN_HAND) {
            sayCute(player);
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        this.setDeltaMovement(Vec3.ZERO);

        if (killCooldown > 0) killCooldown--;
        if (chatCooldown > 0) chatCooldown--;

        Player player = this.level().getNearestPlayer(this, 100.0);
        
        if (player instanceof ServerPlayer serverPlayer) {
            double distance = this.distanceTo(player);
            tickTimer++;
            
            this.lookAt(player, 180, 180);

            if (distance < 2.5) {
                sayCute(serverPlayer);
            }

            boolean isLooking = isPlayerLookingAtMe(serverPlayer);
            
            if (distance > 25.0) {
                if (tickTimer % 40 == 0) smartTeleport(serverPlayer, 15.0, 20.0);
            } 
            else if (distance > 6.0 && isLooking && tickTimer % 60 == 0) {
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
}