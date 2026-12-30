package com.exemplo.minime.client;

import com.exemplo.minime.MiniMeMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class MiniMeClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(MiniMeMod.MINI_ME, MiniMeRenderer::new);
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.minime.break", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.minime"));
        KeyBinding attack = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.minime.attack", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_X, "category.minime"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (attack.wasPressed()) {
                if (client.player != null) {
                    ClientPlayNetworking.send(MiniMeMod.ATTACK_PACKET, PacketByteBufs.empty());
                }
            }
            while (key.wasPressed()) {
                if (client.player != null) {
                    ClientPlayNetworking.send(MiniMeMod.BREAK_PACKET, PacketByteBufs.empty());
                }
            }
        });
    }
}
