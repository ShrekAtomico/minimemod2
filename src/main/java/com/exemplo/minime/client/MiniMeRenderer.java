package com.exemplo.minime.client;

import com.exemplo.minime.MiniMeEntity;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class MiniMeRenderer extends LivingEntityRenderer<MiniMeEntity, PlayerEntityModel<MiniMeEntity>> {
    private final PlayerEntityModel<MiniMeEntity> wide;
    private final PlayerEntityModel<MiniMeEntity> slim;

    public MiniMeRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER), false), 0.25f);
        addFeature(new ArmorFeatureRenderer<>(this,
                new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_INNER_ARMOR)),
                new BipedEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_OUTER_ARMOR)),
                ctx.getModelManager()));
        addFeature(new HeldItemFeatureRenderer<>(this, ctx.getHeldItemRenderer()));
        wide = this.model;
        slim = new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public void render(MiniMeEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light) {
        boolean isSlim = entity.getOwnerPlayer() instanceof AbstractClientPlayerEntity p && p.getModel().equals("slim");
        this.model = isSlim ? slim : wide;
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    protected void scale(MiniMeEntity entity, MatrixStack matrices, float amount) {
        matrices.scale(0.5f, 0.5f, 0.5f);
    }

    @Override
    protected boolean hasLabel(MiniMeEntity entity) {
        return false;
    }

    @Override
    public Identifier getTexture(MiniMeEntity entity) {
        if (entity.getOwnerPlayer() instanceof AbstractClientPlayerEntity player) {
            return player.getSkinTexture();
        }
        return DefaultSkinHelper.getTexture();
    }
}
