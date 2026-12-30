package com.exemplo.minime;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.ThrownEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;

public class MiniMeEntity extends ThrownEntity {
    public MiniMeEntity(EntityType<? extends MiniMeEntity> type, World world) {
        super(type, world);
    }

    public MiniMeEntity(World world, LivingEntity owner) {
        super(MiniMeMod.MINI_ME, owner, world);
    }

    @Override
    protected void initDataTracker() {
    }

    @Override
    protected void onEntityHit(EntityHitResult hit) {
        super.onEntityHit(hit);
        hit.getEntity().damage(getDamageSources().thrown(this, getOwner()), 6.0f); // 3 corações
    }

    @Override
    protected void onCollision(HitResult hit) {
        super.onCollision(hit);
        if (getWorld() instanceof ServerWorld server) {
            server.spawnParticles(ParticleTypes.POOF, getX(), getY() + 0.4, getZ(), 12, 0.2, 0.3, 0.2, 0.02);
            discard();
        }
    }
}
