package com.forgecraft.forging;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.forgecraft.registry.ModComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * 料身上的温度，照 docs/工具.md §3.1 的烧料一段。
 *
 * <p>温度与测量时刻一起进 {@code forgecraft:stock_heat} 组件：在炉里由炉子每 tick
 * 改写；出炉后不再 tick——读的时候按世界时间折算（{@link #temperatureAt(long, ForgeMaterial)}），
 * 所以料躺在背包、箱子或地上都会自己凉，不用给物品额外挂 tick。
 *
 * <p>料与件的温度分开记：件用 {@link ForgePartData}；料是原版物品，改不了它的类，
 * 所以另挂一份组件。凉回常温就摘掉组件，好和没烧过的锭重新叠成一摞。
 */
public record StockHeat(float temperature, long measuredAt) {
    /** 首版能烧的料：与 {@code #forgecraft:forge_stock} 同步；新料照这张表添一行。 */
    private static final Map<Item, ForgeMaterial> MATERIALS = Map.of(
            Items.IRON_INGOT, ForgeMaterial.IRON,
            Items.GOLD_INGOT, ForgeMaterial.GOLD,
            Items.DIAMOND, ForgeMaterial.DIAMOND,
            Items.NETHERITE_INGOT, ForgeMaterial.NETHERITE);

    public static final Codec<StockHeat> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("temperature").forGetter(StockHeat::temperature),
            Codec.LONG.fieldOf("measured_at").forGetter(StockHeat::measuredAt)
    ).apply(instance, StockHeat::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, StockHeat> STREAM_CODEC =
            ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public StockHeat {
        temperature = Mth.clamp(temperature, (float) ForgePartData.AMBIENT, (float) ForgePartData.MAX_TEMPERATURE);
        measuredAt = Math.max(0L, measuredAt);
    }

    /** 从测量时刻凉到 {@code now} 之后的温度；冷却速度按料自己的表（docs/材料.md §1）。 */
    public float temperatureAt(long now, ForgeMaterial material) {
        long elapsed = Math.max(0L, now - measuredAt);
        if (elapsed == 0L) {
            return temperature;
        }
        float cooled = material.coolingPerSecond() / 20.0F * elapsed;
        return Math.max(ForgePartData.AMBIENT, temperature - cooled);
    }

    /** 这摞料认哪一种料；不是能烧的料给 {@code null}。 */
    @Nullable
    public static ForgeMaterial materialOf(ItemStack stack) {
        return stack.isEmpty() ? null : MATERIALS.get(stack.getItem());
    }

    /** 料身上的温度数据；没烧过的料给 {@code null}。 */
    @Nullable
    public static StockHeat of(ItemStack stack) {
        return stack.get(ModComponents.STOCK_HEAT.get());
    }

    /** 此刻的温度；没烧过的料按常温算。 */
    public static float temperatureOf(ItemStack stack, long now) {
        StockHeat heat = of(stack);
        ForgeMaterial material = materialOf(stack);
        if (heat == null || material == null) {
            return ForgePartData.AMBIENT;
        }
        return heat.temperatureAt(now, material);
    }

    /** 此刻的火候词；没烧过的料是“冷”。 */
    public static HeatState stateOf(ItemStack stack, long now) {
        ForgeMaterial material = materialOf(stack);
        if (material == null) {
            return HeatState.COLD;
        }
        return HeatState.of(material, Math.round(temperatureOf(stack, now)));
    }

    /** 能不能进炉、上砧当料。 */
    public static boolean isHeatable(ItemStack stack) {
        return materialOf(stack) != null;
    }

    /** 凉回常温了没有；调用方据此摘组件。 */
    public static boolean isCold(ItemStack stack, long now) {
        return temperatureOf(stack, now) <= ForgePartData.AMBIENT + 0.01F;
    }

    /** 写温度；冷到常温就摘组件，让这摞锭重新和冷锭叠。 */
    public static void set(ItemStack stack, float temperature, long now) {
        if (!isHeatable(stack)) {
            return;
        }
        if (temperature <= ForgePartData.AMBIENT + 0.01F) {
            clear(stack);
            return;
        }
        stack.set(ModComponents.STOCK_HEAT.get(), new StockHeat(temperature, now));
    }

    /** 摘掉温度数据。 */
    public static void clear(ItemStack stack) {
        stack.remove(ModComponents.STOCK_HEAT.get());
    }
}
