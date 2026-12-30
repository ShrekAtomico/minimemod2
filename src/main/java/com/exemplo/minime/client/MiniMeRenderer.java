package com.exemplo.minime.client;

import com.exemplo.minime.MiniMeEntity;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public class MiniMeRenderer extends EntityRenderer<MiniMeEntity> {
    private final PlayerEntityModel<LivingEntity> wide;
    private final PlayerEntityModel<LivingEntity> slim;

    public MiniMeRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        wide = pose(new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER), false));
        slim = pose(new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_SLIM), true));
    }

    // braços esticados para a frente, como se estivesse voando
    private static PlayerEntityModel<LivingEntity> pose(PlayerEntityModel<LivingEntity> m) {
        m.child = false;
        m.rightArm.pitch = m.leftArm.pitch = -MathHelper.HALF_PI;
        m.rightSleeve.copyTransform(m.rightArm);
        m.leftSleeve.copyTransform(m.leftArm);
        return m;
    }

    @Override
    public void render(MiniMeEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light) {
        boolean isSlim = entity.getOwner() instanceof AbstractClientPlayerEntity p && p.getModel().equals("slim");
        PlayerEntityModel<LivingEntity> model = isSlim ? slim : wide;

        matrices.push();
        matrices.scale(0.5f, 0.5f, 0.5f); // tamanho da mini versão
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(
                180.0f + MathHelper.lerp(tickDelta, entity.prevYaw, entity.getYaw())));
        matrices.scale(-1.0f, -1.0f, 1.0f);
        matrices.translate(0.0f, -1.501f, 0.0f);
        VertexConsumer buffer = vertexConsumers.getBuffer(model.getLayer(getTexture(entity)));
        model.render(matrices, buffer, light, OverlayTexture.DEFAULT_UV, 1f, 1f, 1f, 1f);
        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
    }

    @Override
    public Identifier getTexture(MiniMeEntity entity) {
        if (entity.getOwner() instanceof AbstractClientPlayerEntity player) {
            return player.getSkinTexture();
        }
        return DefaultSkinHelper.getTexture();
    }
}
