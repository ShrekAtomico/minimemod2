package com.exemplo.minime;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.ProjectileUtil;

public class MiniMeMod implements ModInitializer {
    public static final Identifier BREAK_PACKET = new Identifier("minime", "break_block");

    public static final Identifier ATTACK_PACKET = new Identifier("minime", "attack");

    public static final EntityType<MiniMeEntity> MINI_ME = Registry.register(
            Registries.ENTITY_TYPE, new Identifier("minime", "mini_me"),
            FabricEntityTypeBuilder.<MiniMeEntity>create(SpawnGroup.MISC, MiniMeEntity::new)
                    .dimensions(EntityDimensions.fixed(0.4f, 0.9f))
                    .trackRangeChunks(8)
                    .build());

    public static final Item GUN = Registry.register(
            Registries.ITEM, new Identifier("minime", "minime_gun"),
            new MiniMeGunItem(new Item.Settings().maxDamage(250)));

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(MINI_ME, MiniMeEntity.createAttributes());
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(GUN));
        ServerPlayNetworking.registerGlobalReceiver(BREAK_PACKET,
                (server, player, handler, buf, sender) -> server.execute(() -> orderBreak(player)));
        ServerPlayNetworking.registerGlobalReceiver(ATTACK_PACKET,
                (server, player, handler, buf, sender) -> server.execute(() -> orderAttack(player)));
    }

    private static void orderAttack(ServerPlayerEntity player) {
        Vec3d start = player.getEyePos();
        Vec3d reach = player.getRotationVector().multiply(32.0);
        EntityHitResult hit = ProjectileUtil.raycast(player, start, start.add(reach),
                player.getBoundingBox().stretch(reach).expand(1.0),
                e -> e instanceof MobEntity && !(e instanceof MiniMeEntity) && e.isAlive(), 32.0 * 32.0);
        if (hit == null || !(hit.getEntity() instanceof MobEntity target) || !player.canSee(target)) return;
        for (MiniMeEntity mini : player.getServerWorld().getEntitiesByClass(MiniMeEntity.class,
                player.getBoundingBox().expand(48), m -> m.isOwnedBy(player))) {
            mini.orderAttack(target);
        }
    }

    // manda as suas miniaturas quebrarem o bloco que você está olhando
    private static void orderBreak(ServerPlayerEntity player) {
        HitResult hit = player.raycast(20.0, 0.0f, false);
        if (hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = ((BlockHitResult) hit).getBlockPos();
        if (!player.canModifyBlocks() || !player.getServerWorld().canPlayerModifyAt(player, pos)) return;
        for (MiniMeEntity mini : player.getServerWorld().getEntitiesByClass(MiniMeEntity.class,
                player.getBoundingBox().expand(48), m -> m.isOwnedBy(player))) {
            mini.setBlockTarget(pos);
        }
    }
}
