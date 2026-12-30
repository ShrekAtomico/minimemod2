package com.exemplo.minime;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class MiniMeMod implements ModInitializer {
    public static final EntityType<MiniMeEntity> MINI_ME = Registry.register(
            Registries.ENTITY_TYPE, new Identifier("minime", "mini_me"),
            FabricEntityTypeBuilder.<MiniMeEntity>create(SpawnGroup.MISC, MiniMeEntity::new)
                    .dimensions(EntityDimensions.fixed(0.5f, 0.9f))
                    .trackRangeChunks(4)
                    .trackedUpdateRate(10)
                    .build());

    public static final Item GUN = Registry.register(
            Registries.ITEM, new Identifier("minime", "minime_gun"),
            new MiniMeGunItem(new Item.Settings().maxDamage(250)));

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(GUN));
    }
}
