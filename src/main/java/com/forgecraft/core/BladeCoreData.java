package com.forgecraft.core;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * The full snapshot stored inside a blade core: the weapon itself (all of its
 * components, including {@link ForgeData}) plus the memory sparks left and the
 * cause of the shatter.
 */
public record BladeCoreData(ItemStack weapon, UUID coreId, int memory, ShatterCause cause) {
    public static final int MAX_MEMORY = 3;

    public static final Codec<BladeCoreData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            ItemStack.CODEC.fieldOf("weapon").forGetter(BladeCoreData::weapon),
            Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("core_id").forGetter(BladeCoreData::coreId),
            Codec.INT.optionalFieldOf("memory", MAX_MEMORY).forGetter(BladeCoreData::memory),
            Codec.STRING.xmap(ShatterCause::byName, ShatterCause::getSerializedName)
                    .optionalFieldOf("cause", ShatterCause.COMBAT).forGetter(BladeCoreData::cause)
    ).apply(inst, BladeCoreData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, BladeCoreData> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public BladeCoreData {
        memory = Math.max(0, Math.min(memory, MAX_MEMORY));
        if (cause == null) {
            cause = ShatterCause.COMBAT;
        }
        weapon = weapon.copy();
    }

    public static BladeCoreData of(ItemStack weapon, ShatterCause cause) {
        ItemStack snapshot = weapon.copy();
        // A core can never contain another core.
        snapshot.remove(com.forgecraft.registry.ModComponents.BLADE_CORE.get());
        return new BladeCoreData(snapshot, UUID.randomUUID(), MAX_MEMORY, cause);
    }

    public boolean isExhausted() {
        return this.memory <= 0;
    }

    public String weaponName() {
        return this.weapon.getHoverName().getString();
    }

    public boolean isEnchanted() {
        return this.weapon.has(DataComponents.ENCHANTMENTS) && !this.weapon.getOrDefault(DataComponents.ENCHANTMENTS, net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).isEmpty();
    }

    public BladeCoreData withMemory(int newMemory) {
        return new BladeCoreData(this.weapon, this.coreId, newMemory, this.cause);
    }
}
