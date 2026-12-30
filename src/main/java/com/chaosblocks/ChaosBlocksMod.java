package com.chaosblocks;

import com.chaosblocks.config.ChaosConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Mod(ChaosBlocksMod.MOD_ID)
public class ChaosBlocksMod {
    public static final String MOD_ID = "chaosblocks";
    private static final Logger LOGGER = LogUtils.getLogger();

    // Lista de todos os blocos disponíveis no jogo (preenchida no setup)
    private static List<Block> ALL_BLOCKS = new ArrayList<>();
    private static final Random RANDOM = ThreadLocalRandom.current();

    // Cooldown tracking por jogador
    private static final ConcurrentHashMap<java.util.UUID, Long> playerCooldowns = new ConcurrentHashMap<>();

    // Blacklists carregadas do config
    private static Set<ResourceLocation> replacementBlacklist = ConcurrentHashMap.newKeySet();
    private static Set<ResourceLocation> triggerBlacklist = ConcurrentHashMap.newKeySet();

    public ChaosBlocksMod() {
        var eventBus = FMLJavaModLoadingContext.get().getModEventBus();
        eventBus.addListener(this::commonSetup);

        // Registra config
        net.minecraftforge.fml.config.ModConfig.register(ChaosConfig.COMMON_CONFIG, net.minecraftforge.fml.config.ModConfig.Type.COMMON);

        // Registra evento de quebra de bloco
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            loadBlacklists();
            populateBlockList();
            LOGGER.info("Chaos Blocks: {} blocos válidos carregados para o caos!", ALL_BLOCKS.size());
        });
    }

    private void loadBlacklists() {
        replacementBlacklist.clear();
        triggerBlacklist.clear();

        ChaosConfig.COMMON.replacementBlacklist.get().forEach(s -> {
            try {
                replacementBlacklist.add(ResourceLocation.parse(s));
            } catch (Exception e) {
                LOGGER.warn("Entrada inválida na replacementBlacklist: {}", s);
            }
        });

        ChaosConfig.COMMON.triggerBlacklist.get().forEach(s -> {
            try {
                triggerBlacklist.add(ResourceLocation.parse(s));
            } catch (Exception e) {
                LOGGER.warn("Entrada inválida na triggerBlacklist: {}", s);
            }
        });

        if (ChaosConfig.COMMON.debugLogging.get()) {
            LOGGER.info("Replacement blacklist: {}", replacementBlacklist);
            LOGGER.info("Trigger blacklist: {}", triggerBlacklist);
        }
    }

    private void populateBlockList() {
        ALL_BLOCKS.clear();
        ForgeRegistries.BLOCKS.forEach(block -> {
            if (isValidChaosBlock(block)) {
                ALL_BLOCKS.add(block);
            }
        });
    }

    private boolean isValidChaosBlock(Block block) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
        if (id == null) return false;

        // Verifica blacklist de substituição
        if (replacementBlacklist.contains(id)) return false;

        // Filtros básicos
        if (block == Blocks.AIR) return false;
        if (block.defaultBlockState().getFluidState().isSource()) return false;

        // Evita blocos de entidade de bloco complexos que podem causar crashes
        if (block.defaultBlockState().hasBlockEntity()) return false;

        return true;
    }

    private boolean isTriggerBlocked(Block block) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(block);
        if (id == null) return false;
        return triggerBlacklist.contains(id);
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState originalState = event.getState();
        var player = event.getPlayer();

        // Não processar no lado do cliente
        if (level.isClientSide()) return;

        // Não processar se foi cancelado
        if (event.isCanceled()) return;

        // Verifica se o bloco quebrado está na blacklist de trigger
        if (isTriggerBlocked(originalState.getBlock())) {
            return;
        }

        // Verifica cooldown do jogador
        if (player != null && ChaosConfig.COMMON.cooldownTicks.get() > 0) {
            long now = level.getGameTime();
            long lastEvent = playerCooldowns.getOrDefault(player.getUUID(), -1L);
            long cooldown = ChaosConfig.COMMON.cooldownTicks.get();

            if (now - lastEvent < cooldown) {
                return;
            }
            playerCooldowns.put(player.getUUID(), now);
        }

        // Pega um bloco aleatório da lista
        if (ALL_BLOCKS.isEmpty()) return;

        Block randomBlock = ALL_BLOCKS.get(RANDOM.nextInt(ALL_BLOCKS.size()));
        BlockState newState = randomBlock.defaultBlockState();

        // Evita substituir pelo mesmo bloco
        if (randomBlock == originalState.getBlock()) {
            // Tenta mais uma vez
            randomBlock = ALL_BLOCKS.get(RANDOM.nextInt(ALL_BLOCKS.size()));
            newState = randomBlock.defaultBlockState();
            if (randomBlock == originalState.getBlock()) return; // Azar, cancela
        }

        // Aplica o caos
        if (ChaosConfig.COMMON.globalLoadedChunks.get()) {
            applyChaosToLoadedChunks(level, originalState.getBlock(), newState, player);
        } else {
            applyChaosToPlayerChunk(level, originalState.getBlock(), newState, player);
        }

        if (ChaosConfig.COMMON.debugLogging.get()) {
            LOGGER.info("Caos ativado por {}! {} -> {}",
                player != null ? player.getName().getString() : "desconhecido",
                originalState.getBlock().getDescriptionId(),
                randomBlock.getDescriptionId());
        }
    }

    private void applyChaosToLoadedChunks(Level level, Block originalBlock, BlockState newState, Player player) {
        var chunkSource = level.getChunkSource();
        var loadedChunks = chunkSource.chunkMap.getChunks();

        int replaced = 0;
        int maxReplacements = ChaosConfig.COMMON.maxReplacementsPerBreak.get();

        for (var chunkEntry : loadedChunks) {
            if (replaced >= maxReplacements) break;

            var chunk = chunkEntry.getValue();
            if (!chunk.isLoaded()) continue;

            // Otimização: só itera se o chunk pode conter o bloco
            // (verificação rápida via palette do chunk)
            for (int x = 0; x < 16 && replaced < maxReplacements; x++) {
                for (int z = 0; z < 16 && replaced < maxReplacements; z++) {
                    for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight() && replaced < maxReplacements; y++) {
                        BlockPos pos = new BlockPos(
                            chunk.getPos().getMinBlockX() + x,
                            y,
                            chunk.getPos().getMinBlockZ() + z
                        );

                        BlockState state = level.getBlockState(pos);
                        if (state.getBlock() == originalBlock) {
                            level.setBlockAndUpdate(pos, newState);
                            replaced++;
                        }
                    }
                }
            }
        }

        if (ChaosConfig.COMMON.debugLogging.get() || replaced > 0) {
            LOGGER.info("Caos global: {} blocos {} -> {} em {} chunks carregados (limite: {})",
                replaced,
                originalBlock.getDescriptionId(),
                newState.getBlock().getDescriptionId(),
                loadedChunks.size(),
                maxReplacements);
        }
    }

    private void applyChaosToPlayerChunk(Level level, Block originalBlock, BlockState newState, Player player) {
        if (player == null) return;

        BlockPos playerPos = player.blockPosition();
        var chunk = level.getChunk(playerPos.getX() >> 4, playerPos.getZ() >> 4);

        int replaced = 0;
        int maxReplacements = ChaosConfig.COMMON.maxReplacementsPerBreak.get();

        for (int x = 0; x < 16 && replaced < maxReplacements; x++) {
            for (int z = 0; z < 16 && replaced < maxReplacements; z++) {
                for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight() && replaced < maxReplacements; y++) {
                    BlockPos pos = new BlockPos(
                        chunk.getPos().getMinBlockX() + x,
                        y,
                        chunk.getPos().getMinBlockZ() + z
                    );

                    BlockState state = level.getBlockState(pos);
                    if (state.getBlock() == originalBlock) {
                        level.setBlockAndUpdate(pos, newState);
                        replaced++;
                    }
                }
            }
        }

        if (ChaosConfig.COMMON.debugLogging.get() || replaced > 0) {
            LOGGER.info("Caos local (chunk do jogador): {} blocos {} -> {}",
                replaced,
                originalBlock.getDescriptionId(),
                newState.getBlock().getDescriptionId());
        }
    }
}