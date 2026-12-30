package com.chaosblocks.config;

import net.minecraftforge.common.ForgeConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public class ChaosConfig {
    public static final ForgeConfigSpec COMMON_CONFIG;
    public static final Common COMMON;

    static {
        final Pair<Common, ForgeConfigSpec> specPair = new ForgeConfigSpec.Builder().configure(Common::new);
        COMMON_CONFIG = specPair.getRight();
        COMMON = specPair.getLeft();
    }

    public static class Common {
        // Máximo de substituições por evento de quebra (evita lag/freeze)
        public final ForgeConfigSpec.IntValue maxReplacementsPerBreak;

        // Se deve aplicar em todos os chunks carregados ou só no chunk do jogador
        public final ForgeConfigSpec.BooleanValue globalLoadedChunks;

        // Cooldown em ticks entre eventos de caos (0 = sem cooldown)
        public final ForgeConfigSpec.IntValue cooldownTicks;

        // Lista de blocos que NÃO podem ser escolhidos como substituição (registry names)
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> replacementBlacklist;

        // Lista de blocos que NÃO ativam o caos quando quebrados
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> triggerBlacklist;

        // Debug logging
        public final ForgeConfigSpec.BooleanValue debugLogging;

        Common(ForgeConfigSpec.Builder builder) {
            builder.push("general");

            maxReplacementsPerBreak = builder
                .comment("Máximo de blocos substituídos por evento de quebra (0 = ilimitado, perigoso!)")
                .defineInRange("maxReplacementsPerBreak", 50000, 0, Integer.MAX_VALUE);

            globalLoadedChunks = builder
                .comment("Se true, afeta TODOS chunks carregados. Se false, só o chunk do jogador.")
                .define("globalLoadedChunks", true);

            cooldownTicks = builder
                .comment("Cooldown em ticks (20 ticks = 1 segundo) entre eventos de caos")
                .defineInRange("cooldownTicks", 0, 0, 1000);

            builder.pop();

            builder.push("blacklists");

            replacementBlacklist = builder
                .comment("Blocos que NUNCA serão escolhidos como substituição (registry names, ex: minecraft:bedrock)")
                .defineList("replacementBlacklist", List.of(
                    "minecraft:bedrock",
                    "minecraft:end_portal",
                    "minecraft:end_portal_frame",
                    "minecraft:command_block",
                    "minecraft:chain_command_block",
                    "minecraft:repeating_command_block",
                    "minecraft:structure_block",
                    "minecraft:jigsaw",
                    "minecraft:barrier",
                    "minecraft:light",
                    "minecraft:moving_piston",
                    "minecraft:end_gateway",
                    "minecraft:lava",
                    "minecraft:water"
                ), s -> s instanceof String);

            triggerBlacklist = builder
                .comment("Blocos que NÃO ativam o caos quando quebrados")
                .defineList("triggerBlacklist", List.of(
                    "minecraft:air",
                    "minecraft:bedrock"
                ), s -> s instanceof String);

            builder.pop();

            builder.push("debug");
            debugLogging = builder
                .comment("Log detalhado no console")
                .define("debugLogging", false);
            builder.pop();
        }
    }
}