package com.exemplo.minime;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ItemScatterer;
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

    private final SimpleInventory inventory = new SimpleInventory(9) {
        @Override
        public boolean canPlayerUse(PlayerEntity player) {
            return isAlive() && squaredDistanceTo(player) < 64.0;
        }
    };

    public MiniMeEntity(EntityType<? extends MiniMeEntity> type, World world) {
        super(type, world);
        // os itens caem só uma vez, pelo inventário
        for (EquipmentSlot slot : EquipmentSlot.values()) setEquipmentDropChance(slot, 0.0f);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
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
        if (getWorld().isClient || !isAlive()) return;
        if (age % 5 == 0) equipBest();
        if (age % 40 == 0) eat();
        // some depois de 2 minutos, só se não estiver guardando itens
        if (age > 20 * 120 && inventory.isEmpty()) discard();
    }

    public void orderAttack(LivingEntity target) {
        blockTarget = null;
        setTarget(target);
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!player.isSneaking()) return ActionResult.PASS;
        if (!getWorld().isClient && isOwnedBy(player)) {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, playerInventory, p) -> new GenericContainerScreenHandler(
                            ScreenHandlerType.GENERIC_9X1, syncId, playerInventory, inventory, 1),
                    getName()));
        }
        return ActionResult.success(getWorld().isClient);
    }

    // veste a melhor armadura e segura a melhor ferramenta ou arma
    private void equipBest() {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack best = ItemStack.EMPTY;
            int protection = -1;
            for (int i = 0; i < inventory.size(); i++) {
                ItemStack stack = inventory.getStack(i);
                if (stack.getItem() instanceof ArmorItem armor && armor.getSlotType() == slot
                        && armor.getProtection() > protection) {
                    best = stack;
                    protection = armor.getProtection();
                }
            }
            wear(slot, best);
        }

        BlockState mining = blockTarget == null ? null : getWorld().getBlockState(blockTarget);
        ItemStack hand = ItemStack.EMPTY;
        double bestScore = -1000;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isEmpty() || stack.getItem() instanceof ArmorItem) continue;
            double score = mining != null
                    ? stack.getMiningSpeedMultiplier(mining) + (stack.isSuitableFor(mining) ? 100 : 0)
                    : stack.getAttributeModifiers(EquipmentSlot.MAINHAND)
                            .get(EntityAttributes.GENERIC_ATTACK_DAMAGE)
                            .stream().mapToDouble(m -> m.getValue()).sum();
            if (score > bestScore) {
                bestScore = score;
                hand = stack;
            }
        }
        wear(EquipmentSlot.MAINHAND, hand);
    }

    // usa o mesmo ItemStack do inventário, assim o desgaste vale para o item real
    private void wear(EquipmentSlot slot, ItemStack stack) {
        if (getEquippedStack(slot) != stack) equipStack(slot, stack);
    }

    private void eat() {
        if (getHealth() >= getMaxHealth()) return;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (stack.isFood()) {
                heal(stack.getItem().getFoodComponent().getHunger());
                stack.decrement(1);
                inventory.markDirty();
                playSound(SoundEvents.ENTITY_GENERIC_EAT, 1.0f, 1.4f);
                return;
            }
        }
    }

    @Override
    public boolean tryAttack(Entity target) {
        equipBest();
        swingHand(Hand.MAIN_HAND);
        boolean hit = super.tryAttack(target);
        if (hit) getMainHandStack().damage(1, this, e -> e.sendEquipmentBreakStatus(EquipmentSlot.MAINHAND));
        return hit;
    }

    @Override
    protected void damageArmor(DamageSource source, float amount) {
        int wear = Math.max(1, (int) (amount / 4));
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            getEquippedStack(slot).damage(wear, this, e -> e.sendEquipmentBreakStatus(slot));
        }
    }

    @Override
    protected void dropInventory() {
        super.dropInventory();
        ItemScatterer.spawn(getWorld(), this, inventory);
        inventory.clear();
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean handleFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        net.minecraft.util.collection.DefaultedList<ItemStack> items =
                net.minecraft.util.collection.DefaultedList.ofSize(inventory.size(), ItemStack.EMPTY);
        for (int i = 0; i < inventory.size(); i++) items.set(i, inventory.getStack(i));
        net.minecraft.inventory.Inventories.writeNbt(nbt, items);
        dataTracker.get(OWNER).ifPresent(id -> nbt.putUuid("Owner", id));
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        net.minecraft.util.collection.DefaultedList<ItemStack> items =
                net.minecraft.util.collection.DefaultedList.ofSize(inventory.size(), ItemStack.EMPTY);
        net.minecraft.inventory.Inventories.readNbt(nbt, items);
        for (int i = 0; i < inventory.size(); i++) inventory.setStack(i, items.get(i));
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
            equipBest();
            ItemStack tool = getMainHandStack();
            boolean suitable = !state.isToolRequired() || tool.isSuitableFor(state);
            float speed = Math.max(1.0f, tool.getMiningSpeedMultiplier(state));
            int needed = Math.max(5, (int) (hardness * (suitable ? 30 : 100) / speed));
            progress++;
            getWorld().setBlockBreakingInfo(getId(), current, Math.min(9, progress * 10 / needed));
            if (progress >= needed) {
                if (suitable) {
                    Block.dropStacks(state, getWorld(), current, getWorld().getBlockEntity(current),
                            MiniMeEntity.this, tool);
                }
                getWorld().breakBlock(current, false, MiniMeEntity.this);
                tool.damage(1, MiniMeEntity.this, e -> e.sendEquipmentBreakStatus(EquipmentSlot.MAINHAND));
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
