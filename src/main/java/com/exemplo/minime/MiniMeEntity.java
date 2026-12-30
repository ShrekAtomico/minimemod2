package com.exemplo.minime;

import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;

public class MiniMeEntity extends PathAwareEntity {
    private static final TrackedData<Optional<UUID>> OWNER =
            DataTracker.registerData(MiniMeEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
    private BlockPos blockTarget;

    public MiniMeEntity(EntityType<? extends MiniMeEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(OWNER, Optional.empty());
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new BreakGoal());
        goalSelector.add(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.add(3, new FollowGoal());
        goalSelector.add(4, new LookAroundGoal(this));
        targetSelector.add(1, new RevengeGoal(this));
        targetSelector.add(2, new ActiveTargetGoal<>(this, MobEntity.class, 10, true, false,
                e -> e instanceof Monster));
    }

    public void setOwner(PlayerEntity player) {
        dataTracker.set(OWNER, Optional.of(player.getUuid()));
    }

    public PlayerEntity getOwnerPlayer() {
        return dataTracker.get(OWNER).map(id -> getWorld().getPlayerByUuid(id)).orElse(null);
    }

    public boolean isOwnedBy(PlayerEntity player) {
        return dataTracker.get(OWNER).map(player.getUuid()::equals).orElse(false);
    }

    public void setBlockTarget(BlockPos pos) {
        blockTarget = pos.toImmutable();
    }

    @Override
    public boolean canTarget(LivingEntity target) {
        if (target instanceof MiniMeEntity) return false;
        if (target instanceof PlayerEntity p && isOwnedBy(p)) return false;
        return super.canTarget(target);
    }

    @Override
    public void tickMovement() {
        tickHandSwing();
        super.tickMovement();
        if (!getWorld().isClient && age > 20 * 120) discard(); // some depois de 2 minutos
    }

    @Override
    public boolean handleFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        dataTracker.get(OWNER).ifPresent(id -> nbt.putUuid("Owner", id));
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.containsUuid("Owner")) dataTracker.set(OWNER, Optional.of(nbt.getUuid("Owner")));
    }

    private class BreakGoal extends Goal {
        private BlockPos current;
        private int progress;
        private int walking;

        BreakGoal() {
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            return blockTarget != null;
        }

        @Override
        public boolean shouldRunEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (blockTarget == null) return;
            if (!blockTarget.equals(current)) {
                clearCracks();
                current = blockTarget;
                progress = 0;
                walking = 0;
            }
            BlockState state = getWorld().getBlockState(current);
            float hardness = state.getHardness(getWorld(), current);
            if (state.isAir() || hardness < 0) { // já quebrou, ou é bedrock
                blockTarget = null;
                return;
            }
            double x = current.getX() + 0.5, y = current.getY() + 0.5, z = current.getZ() + 0.5;
            getLookControl().lookAt(x, y, z);
            if (squaredDistanceTo(x, y, z) > 12.0) {
                getNavigation().startMovingTo(x, current.getY(), z, 1.2);
                if (++walking > 200) blockTarget = null; // não alcançou
                return;
            }
            getNavigation().stop();
            if (progress % 6 == 0) swingHand(Hand.MAIN_HAND);
            int needed = Math.max(10, (int) (hardness * 30));
            progress++;
            getWorld().setBlockBreakingInfo(getId(), current, Math.min(9, progress * 10 / needed));
            if (progress >= needed) {
                getWorld().breakBlock(current, true, MiniMeEntity.this);
                blockTarget = null;
            }
        }

        @Override
        public void stop() {
            clearCracks();
            current = null;
        }

        private void clearCracks() {
            if (current != null) getWorld().setBlockBreakingInfo(getId(), current, -1);
        }
    }

    private class FollowGoal extends Goal {
        FollowGoal() {
            setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            PlayerEntity owner = getOwnerPlayer();
            return owner != null && squaredDistanceTo(owner) > 36.0;
        }

        @Override
        public void tick() {
            PlayerEntity owner = getOwnerPlayer();
            if (owner == null) return;
            if (squaredDistanceTo(owner) > 400.0) {
                requestTeleport(owner.getX(), owner.getY(), owner.getZ());
            } else {
                getNavigation().startMovingTo(owner, 1.2);
            }
        }
    }
}
