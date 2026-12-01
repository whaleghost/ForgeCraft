package com.forgecraft.recipe;

import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 原版配方的边界：只留木石（docs/材料.md 2）。
 *
 * <p>铁、金、钻石的工具与甲胄在合成台上一律关掉，下界合金的锻造台升级也一并关，
 * 铁剪同列——它也是铁打的工具；木制、石制工具武器，皮革甲、盾、弩照旧。
 * 剑、镐、斧、锹、锄，加头盔、胸甲、护腿、靴子，每个料九件，四个料 36 条，
 * 再单加一条铁剪，共 37 条。
 *
 * <p>做法是运行期剔除，不覆盖原版配方文件：
 * <ul>
 *   <li>配方管理器在服务器启动后与每次 /reload 后重建，所以挂两个点——
 *       {@link ServerStartedEvent}（开局）和 {@link OnDatapackSyncEvent}
 *       （每次同步前，含 /reload），两边都过滤一次。</li>
 *   <li>同步事件在原版发配方包之前触发（PlayerList 里的调用点），所以改完的
 *       管理器直接进包，客户端拿到的就是剔过的表。</li>
 *   <li>不写 data/minecraft/recipe 覆盖文件：原版一改配方就得跟着抄一遍，
 *       而且删不掉的空配方会留在配方书里露馅。</li>
 * </ul>
 *
 * <p>这只关了"合成"这一个口子。战利品、村民交易、怪物装备三处的金属成品
 * 还没降级成原料，见 docs/材料.md §2 的漏气说明。
 */
public final class VanillaRecipeBoundary {
    private static final Logger LOGGER = LoggerFactory.getLogger("forgecraft");

    /** 一律禁掉的金属装备：铁、金、钻石的九件套，下界合金的九条锻造升级，外加一把铁剪。 */
    private static final Set<ResourceLocation> METAL_GEAR = Set.of(
            id("iron_sword"),
            id("iron_pickaxe"),
            id("iron_axe"),
            id("iron_shovel"),
            id("iron_hoe"),
            id("iron_helmet"),
            id("iron_chestplate"),
            id("iron_leggings"),
            id("iron_boots"),
            id("golden_sword"),
            id("golden_pickaxe"),
            id("golden_axe"),
            id("golden_shovel"),
            id("golden_hoe"),
            id("golden_helmet"),
            id("golden_chestplate"),
            id("golden_leggings"),
            id("golden_boots"),
            id("diamond_sword"),
            id("diamond_pickaxe"),
            id("diamond_axe"),
            id("diamond_shovel"),
            id("diamond_hoe"),
            id("diamond_helmet"),
            id("diamond_chestplate"),
            id("diamond_leggings"),
            id("diamond_boots"),
            id("netherite_sword_smithing"),
            id("netherite_pickaxe_smithing"),
            id("netherite_axe_smithing"),
            id("netherite_shovel_smithing"),
            id("netherite_hoe_smithing"),
            id("netherite_helmet_smithing"),
            id("netherite_chestplate_smithing"),
            id("netherite_leggings_smithing"),
            id("netherite_boots_smithing"),
            // 铁剪：同样是铁打的手持工具；模组自己的「剪」以后再补
            id("shears"));

    private VanillaRecipeBoundary() {
    }

    public static void onServerStarted(ServerStartedEvent event) {
        filter(event.getServer());
    }

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        filter(event.getPlayerList().getServer());
    }

    private static void filter(MinecraftServer server) {
        RecipeManager manager = server.getRecipeManager();
        List<RecipeHolder<?>> all = List.copyOf(manager.getRecipes());
        List<RecipeHolder<?>> kept = all.stream()
                .filter(holder -> !METAL_GEAR.contains(holder.id()))
                .toList();
        int removed = all.size() - kept.size();
        if (removed <= 0) {
            return;
        }
        manager.replaceRecipes(kept);
        LOGGER.info("ForgeCraft: 关掉 {} 条金属装备原版配方，余 {} 条", removed, kept.size());
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }
}
