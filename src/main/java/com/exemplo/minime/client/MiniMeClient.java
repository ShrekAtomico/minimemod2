package com.exemplo.minime.client;

import com.exemplo.minime.MiniMeMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class MiniMeClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(MiniMeMod.MINI_ME, MiniMeRenderer::new);
    }
}
