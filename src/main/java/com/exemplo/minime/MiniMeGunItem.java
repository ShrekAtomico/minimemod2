package com.exemplo.minime;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class MiniMeGunItem extends Item {
    public MiniMeGunItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        world.playSound(null, user.getX(), user.getY(), user.getZ(),
                SoundEvents.ENTITY_CHICKEN_EGG, SoundCategory.PLAYERS, 1.0f, 1.8f);
        if (!world.isClient) {
            MiniMeEntity mini = new MiniMeEntity(MiniMeMod.MINI_ME, world);
            mini.setOwner(user);
            mini.refreshPositionAndAngles(user.getX(), user.getY() + 0.8, user.getZ(), user.getYaw(), 0.0f);
            Vec3d look = user.getRotationVector();
            mini.setVelocity(look.multiply(0.8));
            world.spawnEntity(mini);
            stack.damage(1, user, p -> p.sendToolBreakStatus(hand));
        }
        user.getItemCooldownManager().set(this, 20); // 1 segundo
        return TypedActionResult.success(stack, world.isClient());
    }
}
