package com.forgecraft.block;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import com.forgecraft.ForgeCraftConfig;
import com.forgecraft.core.BladeCoreData;
import com.forgecraft.core.ForgeAnvilTier;
import com.forgecraft.core.ForgeData;
import com.forgecraft.core.ForgeDataUtils;
import com.forgecraft.core.ForgeMark;
import com.forgecraft.core.FuelRegistry;
import com.forgecraft.core.MarkPools;
import com.forgecraft.core.MaterialProfile;
import com.forgecraft.core.MaterialRegistry;
import com.forgecraft.core.QuenchMediaRegistry;
import com.forgecraft.core.Scar;
import com.forgecraft.core.ShatterCause;
import com.forgecraft.forge.ForgeResolver;
import com.forgecraft.forge.ForgeSession;
import com.forgecraft.item.BladeCoreItem;
import com.forgecraft.menu.ForgeAnvilMenu;
import com.forgecraft.registry.ModComponents;
import com.forgecraft.registry.ModItems;
import com.forgecraft.registry.ModTags;

/**
 * The working state of a forge anvil: six slots plus the forging session.
 *
 * <p>Everything here is server authoritative; the client only sees the synced
 * {@link ContainerData} and the slots.</p>
 */
public class ForgeAnvilBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int SLOT_WEAPON = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_CATALYST = 2;
    public static final int SLOT_QUENCH = 3;
    public static final int SLOT_AUX = 4;
    public static final int SLOT_MEDIA = 5;
    public static final int SIZE = 6;

    public static final int DATA_STATE = 0;
    public static final int DATA_HEAT = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_QUALITY = 3;
    public static final int DATA_CRACKS = 4;
    public static final int DATA_RANK = 5;
    public static final int DATA_CAP = 6;
    public static final int DATA_MARKER = 7;
    public static final int DATA_CENTER = 8;
    public static final int DATA_CHOICE_0 = 9;
    public static final int DATA_CHOICE_1 = 10;
    public static final int DATA_CHOICE_2 = 11;
    public static final int DATA_COMBO = 12;
    public static final int DATA_TIER = 13;
    public static final int DATA_MAX_HEAT = 14;
    public static final int DATA_RESULT = 15;
    public static final int DATA_STRIKES = 16;
    public static final int DATA_LOCKED_PROGRESS = 17;
    public static final int DATA_COUNT = 18;

    private final ForgeAnvilTier tier;
    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final ForgeSession session = new ForgeSession();
    private int tickCounter;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_STATE -> ForgeAnvilBlockEntity.this.session.state().ordinal();
                case DATA_HEAT -> ForgeAnvilBlockEntity.this.session.heat();
                case DATA_PROGRESS -> ForgeAnvilBlockEntity.this.session.progress();
                case DATA_QUALITY -> ForgeAnvilBlockEntity.this.session.quality();
                case DATA_CRACKS -> ForgeAnvilBlockEntity.this.weaponData().cracks();
                case DATA_RANK -> ForgeAnvilBlockEntity.this.weaponData().rank();
                case DATA_CAP -> ForgeAnvilBlockEntity.this.effectiveCap();
                case DATA_MARKER -> ForgeAnvilBlockEntity.this.session.marker();
                case DATA_CENTER -> ForgeAnvilBlockEntity.this.session.strikeCenter();
                case DATA_CHOICE_0 -> ForgeAnvilBlockEntity.this.choiceOrdinal(0);
                case DATA_CHOICE_1 -> ForgeAnvilBlockEntity.this.choiceOrdinal(1);
                case DATA_CHOICE_2 -> ForgeAnvilBlockEntity.this.choiceOrdinal(2);
                case DATA_COMBO -> ForgeAnvilBlockEntity.this.session.combo();
                case DATA_TIER -> ForgeAnvilBlockEntity.this.tier.ordinal();
                case DATA_MAX_HEAT -> ForgeAnvilBlockEntity.this.session.maxHeat();
                case DATA_RESULT -> ForgeAnvilBlockEntity.this.session.resultCode();
                case DATA_STRIKES -> ForgeAnvilBlockEntity.this.session.strikes();
                case DATA_LOCKED_PROGRESS -> ForgeAnvilBlockEntity.this.weaponData().lockedProgress();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Client side replica only; the authoritative values live on the server.
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public ForgeAnvilBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.tier = state.getBlock() instanceof ForgeAnvilBlock anvil ? anvil.tier() : ForgeAnvilTier.CRUDE;
    }

    public ForgeAnvilTier tier() {
        return this.tier;
    }

    public ForgeSession session() {
        return this.session;
    }

    public ContainerData getDataAccess() {
        return this.dataAccess;
    }

    private ForgeData weaponData() {
        return ForgeDataUtils.getOrEmpty(this.items.get(SLOT_WEAPON));
    }

    private int effectiveCap() {
        ForgeData data = ForgeDataUtils.get(this.items.get(SLOT_WEAPON));
        if (data != null) {
            return ForgeDataUtils.effectiveCap(data, this.tier);
        }
        MaterialProfile profile = MaterialRegistry.get(this.items.get(SLOT_WEAPON));
        return Math.min(this.tier.maxRank(), profile.cap());
    }

    private int choiceOrdinal(int index) {
        ForgeMark mark = this.session.choice(index);
        return mark == null ? 0 : mark.ordinal() + 1;
    }

    // ------------------------------------------------------------------
    // Ticking
    // ------------------------------------------------------------------

    public static void serverTick(Level level, BlockPos pos, BlockState state, ForgeAnvilBlockEntity be) {
        be.tickServer();
    }

    private void tickServer() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        this.tickCounter++;
        if (!this.session.isForging()) {
            return;
        }
        this.session.advanceMarker();
        if (this.tickCounter % ForgeCraftConfig.HEAT_DECAY_INTERVAL.get() == 0 && this.session.heat() > 0) {
            this.session.setHeat(this.session.heat() - 1);
        }
        if (this.session.heat() >= 100) {
            this.resolveQuench(this.findNearbyPlayer(), true);
        } else if (this.session.progress() >= 130) {
            this.resolveQuench(this.findNearbyPlayer(), false);
        }
    }

    @Nullable
    private ServerPlayer findNearbyPlayer() {
        if (this.level instanceof ServerLevel serverLevel) {
            List<ServerPlayer> players = serverLevel.getPlayers(player -> player.distanceToSqr(
                    this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) < 64.0D
                    && player.containerMenu instanceof ForgeAnvilMenu menu && menu.isFor(this));
            if (!players.isEmpty()) {
                return players.get(0);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Actions (all server side)
    // ------------------------------------------------------------------

    public void handleAction(ServerPlayer player, int action, int value) {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        switch (action) {
            case com.forgecraft.forge.ForgeActions.IGNITE -> this.ignite(player);
            case com.forgecraft.forge.ForgeActions.BLOW -> this.blow(player);
            case com.forgecraft.forge.ForgeActions.STRIKE -> this.strike(player, value);
            case com.forgecraft.forge.ForgeActions.QUENCH -> this.quench(player);
            case com.forgecraft.forge.ForgeActions.SELECT_MARK -> this.selectMark(player, value);
            case com.forgecraft.forge.ForgeActions.REPAIR -> this.repair(player);
            case com.forgecraft.forge.ForgeActions.WELD -> this.weld(player);
            case com.forgecraft.forge.ForgeActions.NORMALIZE -> this.normalize(player);
            case com.forgecraft.forge.ForgeActions.DEENCHANT -> this.deEnchant(player);
            case com.forgecraft.forge.ForgeActions.REFORGE -> this.reforge(player);
            case com.forgecraft.forge.ForgeActions.RESTORE -> this.restore(player);
            case com.forgecraft.forge.ForgeActions.PROMOTE -> this.promote(player);
            default -> {
            }
        }
        this.setChanged();
    }

    private void ignite(ServerPlayer player) {
        if (this.session.isForging() || this.session.isSelectingMark()) {
            return;
        }
        ItemStack weapon = this.items.get(SLOT_WEAPON);
        if (weapon.isEmpty() || !ForgeDataUtils.isForgeable(weapon) || weapon.getItem() instanceof BladeCoreItem) {
            this.error(player, "gui.forgecraft.error.weapon");
            return;
        }
        if (ForgeDataUtils.hasEnchantments(weapon)) {
            this.error(player, "gui.forgecraft.error.enchanted");
            return;
        }
        if (!ForgeDataUtils.isWeaponFullDurability(weapon)) {
            this.error(player, "gui.forgecraft.error.durability");
            return;
        }
        MaterialProfile profile = MaterialRegistry.get(weapon);
        ForgeData data = ForgeDataUtils.get(weapon);
        int rank = data == null ? 0 : data.rank();
        int cap = data == null ? Math.min(this.tier.maxRank(), profile.cap())
                : ForgeDataUtils.effectiveCap(data, this.tier);
        if (rank >= cap) {
            this.error(player, "gui.forgecraft.error.cap");
            return;
        }
        ItemStack fuel = this.items.get(SLOT_FUEL);
        if (!FuelRegistry.isFuel(fuel)) {
            this.error(player, "gui.forgecraft.error.fuel");
            return;
        }
        if (data == null) {
            data = ForgeDataUtils.create(weapon, profile, player.getGameProfile().getName());
            ForgeDataUtils.set(weapon, data);
        }
        FuelRegistry.FuelProfile fuelProfile = FuelRegistry.get(fuel);
        fuel.shrink(1);

        ItemStack media = this.items.get(SLOT_QUENCH);
        QuenchMediaRegistry.QuenchProfile quench = QuenchMediaRegistry.get(media);
        if (!media.isEmpty()) {
            media.shrink(1);
        }

        int center = 20 + this.level.random.nextInt(60);
        this.session.start(fuelProfile.maxHeat(), profile.heatGain(), quench, data.lockedProgress(), center);
        this.playSound(SoundEvents.FLINTANDSTEEL_USE, 0.8F, 1.0F);
        this.setChanged();
    }

    private void blow(ServerPlayer player) {
        if (!this.session.isForging()) {
            return;
        }
        this.session.addHeat((int) Math.round(15.0F * this.session.heatGain()));
        this.playSound(SoundEvents.FIRE_EXTINGUISH, 0.4F, 1.4F);
    }

    /** Adds heat, but never past what the chosen fuel can reach. */
    private void addHeat(int amount) {
        this.session.addHeat(amount);
        this.session.setHeat(Math.min(this.session.maxHeat(), this.session.heat()));
    }

    private void strike(ServerPlayer player, int markerValue) {
        if (!this.session.isForging()) {
            return;
        }
        if (this.tickCounter - this.session.lastStrikeTick() < ForgeCraftConfig.STRIKE_COOLDOWN.get()) {
            return;
        }
        ItemStack weapon = this.items.get(SLOT_WEAPON);
        ForgeData data = ForgeDataUtils.get(weapon);
        if (data == null) {
            this.session.reset();
            return;
        }
        int margin = Math.abs(Mth.clamp(markerValue, 0, 99) - this.session.strikeCenter());
        margin = Math.min(margin, 100 - margin);
        boolean perfect = ForgeCraftConfig.SIMPLIFIED_FORGE.get() || margin <= ForgeCraftConfig.PERFECT_WINDOW.get();
        boolean good = margin <= ForgeCraftConfig.GOOD_WINDOW.get();

        MaterialProfile profile = MaterialRegistry.get(weapon);
        double gain = this.session.heatGain();
        if (perfect) {
            int combo = this.session.nextCombo();
            int baseQuality = ForgeCraftConfig.SIMPLIFIED_FORGE.get() ? 3 : 8;
            this.session.addQuality(baseQuality + (combo - 1));
            this.session.addProgress(12);
            this.addHeat((int) Math.round(6.0F * gain));
            this.playSound(SoundEvents.ANVIL_USE, 1.0F, 1.1F);
        } else if (good) {
            this.session.breakCombo();
            this.session.addQuality(3);
            this.session.addProgress(8);
            this.addHeat((int) Math.round(8.0F * gain));
            this.playSound(SoundEvents.ANVIL_USE, 1.0F, 0.9F);
        } else {
            this.session.breakCombo();
            this.session.addQuality(-5);
            this.session.addProgress(2);
            this.addHeat((int) Math.round(14.0F * gain));
            this.playSound(SoundEvents.ANVIL_LAND, 1.0F, 0.8F);
            if (this.level.random.nextDouble() < 0.10D) {
                if (data.cracks() >= ForgeData.MAX_CRACKS) {
                    this.shatter(player, ShatterCause.CRACK);
                    return;
                }
                ForgeDataUtils.set(weapon, data.withCracks(data.cracks() + 1));
                ForgeDataUtils.refreshMaxDamage(weapon, ForgeDataUtils.getOrEmpty(weapon));
                this.error(player, "gui.forgecraft.crack");
                data = ForgeDataUtils.getOrEmpty(weapon);
            }
        }
        this.session.strike();
        this.session.setLastStrikeTick(this.tickCounter);
        this.session.newCenter(20 + this.level.random.nextInt(60));

        if (this.session.heat() >= 100) {
            this.resolveQuench(player, true);
        } else if (this.session.progress() >= 130) {
            this.resolveQuench(player, false);
        } else if (this.session.strikes() >= 12) {
            this.resolveQuench(player, false);
        }
        this.setChanged();
    }

    private void quench(ServerPlayer player) {
        if (!this.session.isForging()) {
            return;
        }
        ItemStack weapon = this.items.get(SLOT_WEAPON);
        ForgeData data = ForgeDataUtils.get(weapon);
        if (data == null) {
            this.session.reset();
            return;
        }
        if (this.session.progress() < 100) {
            ForgeDataUtils.set(weapon, data.withLockedProgress(this.session.progress()));
            this.session.setResultCode(5);
            this.info(player, "gui.forgecraft.locked", this.session.progress());
            this.session.reset();
            return;
        }
        this.resolveQuench(player, this.session.heat() >= 100);
    }

    private void resolveQuench(@Nullable ServerPlayer player, boolean overheat) {
        ItemStack weapon = this.items.get(SLOT_WEAPON);
        ForgeData data = ForgeDataUtils.get(weapon);
        if (data == null) {
            this.session.reset();
            return;
        }
        MaterialProfile profile = MaterialRegistry.get(weapon);
        boolean overheated = overheat || this.session.heat() > profile.heatMax();
        ForgeResolver.Roll roll = ForgeResolver.roll(data, this.session.quality(), this.session.progress(),
                this.session.heat(), profile, this.session.quench(), overheated, this.level.random);

        switch (roll.result()) {
            case SUCCESS -> this.applySuccess(player, weapon, data);
            case CRACK -> this.applyCrack(player, weapon, data);
            case DOWNGRADE -> this.applyDowngrade(player, weapon, data);
            case SHATTER -> this.shatter(player, roll.cause());
            case LOCKED -> this.session.reset();
        }
        this.setChanged();
    }

    private void applySuccess(@Nullable ServerPlayer player, ItemStack weapon, ForgeData data) {
        int newRank = Math.min(ForgeData.MAX_RANK, data.rank() + 1);
        ForgeData updated = data.withRank(newRank)
                .withLockedProgress(0)
                .withForgeCount(data.forgeCount() + 1)
                .withHistory(this.historyLine(player, "rank", newRank));
        ForgeDataUtils.set(weapon, updated);
        this.session.setResultCode(2);
        this.playSound(SoundEvents.ANVIL_USE, 1.0F, 1.6F);

        if (newRank >= 3 && (newRank == 3 || newRank == 6 || newRank == 9)) {
            this.beginMarkSelect(weapon, updated, newRank, false);
            return;
        }
        if (newRank == ForgeData.MAX_RANK) {
            this.beginMarkSelect(weapon, updated, newRank, true);
            return;
        }
        this.info(player, "gui.forgecraft.success", newRank, updated.lineagePeak());
        this.session.reset();
    }

    private void beginMarkSelect(ItemStack weapon, ForgeData data, int rank, boolean master) {
        List<ForgeMark> pool = MarkPools.poolFor(rank);
        List<ForgeMark> candidates = new ArrayList<>();
        for (ForgeMark mark : pool) {
            if (master != mark.isMaster()) {
                continue;
            }
            if (data.layers(mark) >= mark.maxLayers()) {
                continue;
            }
            candidates.add(mark);
        }
        if (candidates.isEmpty()) {
            candidates.addAll(pool);
        }
        List<ForgeMark> choices = new ArrayList<>();
        java.util.Random random = new java.util.Random(this.level.random.nextLong());
        while (choices.size() < 3 && !candidates.isEmpty()) {
            choices.add(candidates.remove(random.nextInt(candidates.size())));
        }
        this.session.beginMarkSelect(choices, rank);
        this.session.setResultCode(3);
    }

    private void selectMark(ServerPlayer player, int index) {
        if (!this.session.isSelectingMark()) {
            return;
        }
        ForgeMark mark = this.session.choice(index);
        if (mark == null) {
            return;
        }
        ItemStack weapon = this.items.get(SLOT_WEAPON);
        ForgeData data = ForgeDataUtils.get(weapon);
        if (data == null) {
            this.session.reset();
            return;
        }
        ForgeData updated = data.withAddedMark(mark).withHistory(this.historyLine(player, "mark", mark.key()));
        ForgeDataUtils.set(weapon, updated);
        this.info(player, "gui.forgecraft.mark_chosen", Component.translatable(mark.translationKey()));
        this.session.reset();
        this.setChanged();
    }

    private void applyCrack(@Nullable ServerPlayer player, ItemStack weapon, ForgeData data) {
        ForgeData updated = data.withCracks(data.cracks() + 1).withLockedProgress(0)
                .withHistory(this.historyLine(player, "crack", data.cracks() + 1));
        ForgeDataUtils.set(weapon, updated);
        ForgeDataUtils.refreshMaxDamage(weapon, updated);
        this.session.setResultCode(4);
        this.session.reset();
        this.error(player, "gui.forgecraft.crack_result", updated.cracks(), ForgeData.MAX_CRACKS);
    }

    private void applyDowngrade(@Nullable ServerPlayer player, ItemStack weapon, ForgeData data) {
        int oldRank = data.rank();
        int newRank = Math.max(0, oldRank - 1);
        ForgeData updated = data.withRank(newRank).withLockedProgress(0)
                .withHistory(this.historyLine(player, "downgrade", newRank));
        if (newRank < ForgeData.markSlotsFor(oldRank)) {
            updated = updated.withoutLastMark();
        }
        ForgeDataUtils.set(weapon, updated);
        ForgeDataUtils.refreshMaxDamage(weapon, updated);
        this.session.setResultCode(4);
        this.session.reset();
        this.error(player, "gui.forgecraft.downgrade", oldRank, newRank);
    }

    public void shatter(@Nullable ServerPlayer player, ShatterCause cause) {
        ItemStack weapon = this.items.get(SLOT_WEAPON);
        ForgeData data = ForgeDataUtils.get(weapon);
        if (weapon.isEmpty()) {
            this.session.reset();
            return;
        }
        int rank = data == null ? 0 : data.rank();
        ItemStack snapshot = weapon.copyWithCount(1);
        this.items.set(SLOT_WEAPON, ItemStack.EMPTY);

        boolean core = !ForgeCraftConfig.HARDCORE_MODE.get()
                && (rank >= 4 || ForgeCraftConfig.BLADE_CORES_FOR_BELOW_FOUR.get());
        if (core) {
            ItemStack coreStack = new ItemStack(ModItems.BLADE_CORE.get());
            coreStack.set(ModComponents.BLADE_CORE.get(), BladeCoreData.of(snapshot, cause));
            this.giveOrDrop(player, coreStack);
            this.info(player, "gui.forgecraft.shattered_core", snapshot.getHoverName());
        } else {
            ItemStack scrap = new ItemStack(ModItems.SCRAP_IRON.get(), Math.max(1, rank / 2));
            this.giveOrDrop(player, scrap);
            this.info(player, "gui.forgecraft.shattered_scrap", snapshot.getHoverName());
        }
        this.playSound(SoundEvents.ITEM_BREAK, 1.0F, 0.7F);
        this.session.reset();
        this.setChanged();
    }

    private void repair(ServerPlayer player) {
        ItemStack weapon = this.items.get(SLOT_WEAPON);
        ForgeData data = ForgeDataUtils.get(weapon);
        if (data == null || weapon.getItem() instanceof BladeCoreItem) {
            this.error(player, "gui.forgecraft.error.forged_only");
            return;
        }
        if (weapon.getDamageValue() <= 0) {
            this.error(player, "gui.forgecraft.error.full");
            return;
        }
        int materialCost = 1 + (data.rank() >= 4 ? 1 : 0) + (data.rank() >= 8 ? 1 : 0);
        if (!this.consumeTagged(SLOT_AUX, materialCost, ModTags.REPAIR_MATERIALS) || !this.consume(SLOT_FUEL, 1)) {
            this.error(player, "gui.forgecraft.error.material", materialCost);
            return;
        }
        weapon.setDamageValue(0);
        ForgeDataUtils.set(weapon, data.withHistory(this.historyLine(player, "repair", 0)));
        this.info(player, "gui.forgecraft.repaired");
        this.playSound(SoundEvents.ANVIL_USE, 0.8F, 1.2F);
    }

    private void weld(ServerPlayer player) {
        if (this.tier.maxRank() < ForgeAnvilTier.STEEL.maxRank()) {
            this.error(player, "gui.forgecraft.error.tier", Component.translatable(ForgeAnvilTier.STEEL.translationKey()));
            return;
        }
        ItemStack weapon = this.items.get(SLOT_WEAPON);
        ForgeData data = ForgeDataUtils.get(weapon);
        if (data == null || weapon.getItem() instanceof BladeCoreItem) {
            this.error(player, "gui.forgecraft.error.forged_only");
            return;
        }
        if (data.cracks() <= 0) {
            this.error(player, "gui.forgecraft.error.no_cracks");
            return;
        }
        if (data.weldCount() >= ForgeData.MAX_WELDS) {
            this.error(player, "gui.forgecraft.error.weld_limit");
            return;
        }
        if (!this.consumeTagged(SLOT_MEDIA, 1, ModTags.HIGH_PURITY_EMBER_DUST)
                || !this.consumeTagged(SLOT_AUX, 2, ModTags.REPAIR_MATERIALS) || !this.consume(SLOT_FUEL, 1)) {
            this.error(player, "gui.forgecraft.error.material", 2);
            return;
        }
        ForgeData updated = data.withCracks(data.cracks() - 1).withWeldCount(data.weldCount() + 1)
                .withHistory(this.historyLine(player, "weld", data.weldCount() + 1));
        ForgeDataUtils.set(weapon, updated);
        ForgeDataUtils.refreshMaxDamage(weapon, updated);
        this.info(player, "gui.forgecraft.welded", updated.weldCount(), ForgeData.MAX_WELDS);
        this.playSound(SoundEvents.ANVIL_USE, 1.0F, 1.3F);
    }

    private void normalize(ServerPlayer player) {
        if (this.tier.maxRank() < ForgeAnvilTier.DWARF.maxRank()) {
            this.error(player, "gui.forgecraft.error.tier", Component.translatable(ForgeAnvilTier.DWARF.translationKey()));
            return;
        }
        ItemStack weapon = this.items.get(SLOT_WEAPON);
        ForgeData data = ForgeDataUtils.get(weapon);
        if (data == null || weapon.getItem() instanceof BladeCoreItem) {
            this.error(player, "gui.forgecraft.error.forged_only");
            return;
        }
        if (data.cracks() <= 0) {
            this.error(player, "gui.forgecraft.error.no_cracks");
            return;
        }
        if (!this.consumeTagged(SLOT_MEDIA, 2, ModTags.HIGH_PURITY_EMBER_DUST)
                || !this.consumeTagged(SLOT_AUX, 4, ModTags.REPAIR_MATERIALS) || !this.consume(SLOT_FUEL, 1)) {
            this.error(player, "gui.forgecraft.error.material", 4);
            return;
        }
        ForgeData updated = data.withCracks(0).withHistory(this.historyLine(player, "normalize", 0));
        ForgeDataUtils.set(weapon, updated);
        ForgeDataUtils.refreshMaxDamage(weapon, updated);
        weapon.setDamageValue(0);
        this.info(player, "gui.forgecraft.normalized");
        this.playSound(SoundEvents.ANVIL_USE, 1.0F, 0.8F);
    }

    private void deEnchant(ServerPlayer player) {
        ItemStack weapon = this.items.get(SLOT_WEAPON);
        if (weapon.isEmpty()) {
            this.error(player, "gui.forgecraft.error.weapon");
            return;
        }
        if (weapon.getItem() instanceof BladeCoreItem) {
            BladeCoreData core = BladeCoreItem.coreData(weapon);
            if (core == null || !core.isEnchanted()) {
                this.error(player, "gui.forgecraft.error.no_enchants");
                return;
            }
            if (!this.consumeTagged(SLOT_MEDIA, 1, ModTags.HIGH_PURITY_EMBER_DUST) || !this.consume(SLOT_FUEL, 1)) {
                this.error(player, "gui.forgecraft.error.material", 1);
                return;
            }
            ItemStack snapshot = core.weapon().copy();
            snapshot.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            weapon.set(ModComponents.BLADE_CORE.get(), new BladeCoreData(snapshot, core.coreId(), core.memory(), core.cause()));
            player.giveExperiencePoints(10);
            this.info(player, "gui.forgecraft.deenchanted");
            return;
        }
        if (!ForgeDataUtils.hasEnchantments(weapon)) {
            this.error(player, "gui.forgecraft.error.no_enchants");
            return;
        }
        if (!this.consumeTagged(SLOT_MEDIA, 1, ModTags.HIGH_PURITY_EMBER_DUST) || !this.consume(SLOT_FUEL, 1)) {
            this.error(player, "gui.forgecraft.error.material", 1);
            return;
        }
        int count = weapon.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).size();
        weapon.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        player.giveExperiencePoints(10 + 5 * count);
        this.info(player, "gui.forgecraft.deenchanted");
        this.playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 1.0F, 0.9F);
    }

    private void reforge(ServerPlayer player) {
        ItemStack coreStack = this.items.get(SLOT_WEAPON);
        BladeCoreData core = BladeCoreItem.coreData(coreStack);
        if (core == null) {
            this.error(player, "gui.forgecraft.error.blade_core");
            return;
        }
        if (core.isExhausted()) {
            this.error(player, "gui.forgecraft.error.exhausted");
            return;
        }
        if (core.isEnchanted()) {
            this.error(player, "gui.forgecraft.error.core_enchanted");
            return;
        }
        ItemStack base = this.items.get(SLOT_AUX);
        if (base.isEmpty() || !ForgeDataUtils.isForgeable(base) || base.getItem() instanceof BladeCoreItem
                || ForgeDataUtils.isForged(base)) {
            this.error(player, "gui.forgecraft.error.base_weapon");
            return;
        }
        if (!sameCategory(core.weapon(), base)) {
            this.error(player, "gui.forgecraft.error.same_type");
            return;
        }
        if (!this.items.get(SLOT_MEDIA).is(ModTags.MEMORY_MEDIA) || !FuelRegistry.isFuel(this.items.get(SLOT_FUEL))) {
            this.error(player, "gui.forgecraft.error.media");
            return;
        }

        ForgeData old = ForgeDataUtils.getOrEmpty(core.weapon());
        MaterialProfile newProfile = MaterialRegistry.get(base);
        int jump = Math.max(0, newProfile.tier() - old.materialTier());
        int newRank = Math.max(0, old.lineagePeak() - 3 - old.rebirths() - jump);

        ItemStack result = base.copyWithCount(1);
        int baseMax = new ItemStack(result.getItem()).getMaxDamage();
        ForgeData data = ForgeData.DEFAULT
                .withBaseMaxDamage(baseMax > 0 ? baseMax : 1)
                .withIdentity(newProfile.cap(), newProfile.tier(), old.forgedBy())
                .withRank(newRank)
                .withLineage(Math.max(old.lineagePeak(), newRank), old.rebirths() + 1)
                .withHistory(this.historyLine(player, "reforge", newRank));
        if (!old.marks().isEmpty()) {
            data = data.withMarks(List.of(old.marks().get(0)));
        }
        Scar scar = Scar.forCause(core.cause());
        if (scar != null) {
            List<net.minecraft.resources.ResourceLocation> scars = new ArrayList<>(old.scars());
            scars.add(scar.id());
            while (scars.size() > 2) {
                scars.remove(0);
            }
            data = data.withScars(scars);
        }
        ForgeDataUtils.set(result, data);
        result.set(DataComponents.CUSTOM_NAME, Component.translatable("weapon.forgecraft.reborn", core.weapon().getHoverName()));

        coreStack.shrink(1);
        base.shrink(1);
        this.items.get(SLOT_MEDIA).shrink(1);
        this.items.get(SLOT_FUEL).shrink(1);
        this.items.set(SLOT_WEAPON, result);
        this.info(player, "gui.forgecraft.reforged", result.getHoverName(), newRank);
        this.playSound(SoundEvents.ANVIL_USE, 1.0F, 1.4F);
    }

    private void restore(ServerPlayer player) {
        ItemStack coreStack = this.items.get(SLOT_WEAPON);
        BladeCoreData core = BladeCoreItem.coreData(coreStack);
        if (core == null) {
            this.error(player, "gui.forgecraft.error.blade_core");
            return;
        }
        ItemStack clockwork = this.items.get(SLOT_AUX);
        if (!clockwork.is(ModItems.CLOCKWORK_OF_REGRET.get())) {
            this.error(player, "gui.forgecraft.error.clockwork");
            return;
        }
        ItemStack restored = core.weapon().copyWithCount(1);
        restored.setDamageValue(0);
        ForgeDataUtils.set(restored, ForgeDataUtils.getOrEmpty(restored).withHistory(this.historyLine(player, "restore", 0)));
        coreStack.shrink(1);
        clockwork.shrink(1);
        this.items.set(SLOT_WEAPON, restored);
        this.info(player, "gui.forgecraft.restored", restored.getHoverName());
        this.playSound(SoundEvents.BELL_RESONATE, 0.8F, 1.0F);
    }

    private void promote(ServerPlayer player) {
        ItemStack weapon = this.items.get(SLOT_WEAPON);
        ForgeData data = ForgeDataUtils.get(weapon);
        if (data == null || data.rank() < 7) {
            this.error(player, "gui.forgecraft.error.promote_rank");
            return;
        }
        ItemStack crystal = this.items.get(SLOT_AUX);
        if (!crystal.is(ModItems.STARFIRE_CRYSTAL.get())) {
            this.error(player, "gui.forgecraft.error.starfire");
            return;
        }
        if (!this.consumeTagged(SLOT_MEDIA, 1, ModTags.FORGE_MATERIALS) || !this.consume(SLOT_FUEL, 1)) {
            this.error(player, "gui.forgecraft.error.material", 1);
            return;
        }
        Item promotedItem;
        if (weapon.getItem() instanceof SwordItem) {
            promotedItem = ModItems.EMBERBLADE.get();
        } else if (weapon.getItem() instanceof AxeItem) {
            promotedItem = ModItems.GRAVEKEEPER.get();
        } else if (weapon.getItem() instanceof MaceItem) {
            promotedItem = ModItems.INQUISITOR.get();
        } else {
            this.error(player, "gui.forgecraft.error.promote_type");
            return;
        }
        ItemStack promoted = new ItemStack(promotedItem);
        ForgeData promotedData = data
                .withRank(Math.max(0, data.rank() - 2))
                .withBaseMaxDamage(promoted.getMaxDamage())
                .withIdentity(ForgeData.MAX_RANK, data.materialTier() + 1, data.forgedBy())
                .withHistory(this.historyLine(player, "promote", 0));
        if (!data.marks().isEmpty()) {
            promotedData = promotedData.withMarks(List.of(data.marks().get(0)));
        }
        ForgeDataUtils.set(promoted, promotedData);
        if (weapon.has(DataComponents.CUSTOM_NAME)) {
            promoted.set(DataComponents.CUSTOM_NAME, weapon.get(DataComponents.CUSTOM_NAME));
        }
        crystal.shrink(1);
        weapon.shrink(1);
        this.items.set(SLOT_WEAPON, promoted);
        this.info(player, "gui.forgecraft.promoted", promoted.getHoverName());
        this.playSound(SoundEvents.ANVIL_USE, 1.0F, 1.8F);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static boolean sameCategory(ItemStack a, ItemStack b) {
        Item itemA = a.getItem();
        Item itemB = b.getItem();
        if (itemA instanceof SwordItem && itemB instanceof SwordItem) {
            return true;
        }
        if (itemA instanceof AxeItem && itemB instanceof AxeItem) {
            return true;
        }
        if (itemA instanceof MaceItem && itemB instanceof MaceItem) {
            return true;
        }
        return itemA == itemB;
    }

    private boolean consumeTagged(int slot, int count, net.minecraft.tags.TagKey<Item> tag) {
        ItemStack stack = this.items.get(slot);
        if (stack.isEmpty() || !stack.is(tag) || stack.getCount() < count) {
            return false;
        }
        stack.shrink(count);
        return true;
    }

    private boolean consume(int slot, int count) {
        ItemStack stack = this.items.get(slot);
        if (stack.isEmpty() || stack.getCount() < count) {
            return false;
        }
        stack.shrink(count);
        return true;
    }

    private void giveOrDrop(@Nullable ServerPlayer player, ItemStack stack) {
        if (player != null && player.getInventory().add(stack)) {
            return;
        }
        if (this.level != null) {
            Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 1.0D,
                    this.worldPosition.getZ() + 0.5D, stack);
        }
    }

    private String historyLine(@Nullable ServerPlayer player, String key, int value) {
        return this.historyLine(player, key, Integer.toString(value));
    }

    private String historyLine(@Nullable ServerPlayer player, String key, String value) {
        String who = player != null ? player.getGameProfile().getName() : "server";
        return who + "|" + key + "|" + value;
    }

    private void playSound(net.minecraft.sounds.SoundEvent event, float volume, float pitch) {
        if (this.level != null) {
            this.level.playSound(null, this.worldPosition, event, SoundSource.BLOCKS, volume, pitch);
        }
    }

    private void error(@Nullable Player player, String key, Object... args) {
        if (player != null) {
            player.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.RED), true);
        }
    }

    private void info(@Nullable Player player, String key, Object... args) {
        if (player != null) {
            player.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.GOLD), true);
        }
    }

    /** Called by the menu when the last viewer closes it. */
    public void onMenuClosed(Player player) {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        if (this.session.isSelectingMark()) {
            ForgeMark first = this.session.choice(0);
            if (first != null) {
                ItemStack weapon = this.items.get(SLOT_WEAPON);
                ForgeData data = ForgeDataUtils.get(weapon);
                if (data != null) {
                    ForgeDataUtils.set(weapon, data.withAddedMark(first)
                            .withHistory(this.historyLine(player instanceof ServerPlayer sp ? sp : null, "mark", first.key())));
                }
            }
            this.session.reset();
            this.setChanged();
        } else if (this.session.isForging()) {
            ItemStack weapon = this.items.get(SLOT_WEAPON);
            ForgeData data = ForgeDataUtils.get(weapon);
            if (data != null) {
                ForgeDataUtils.set(weapon, data.withLockedProgress(this.session.progress()));
            }
            this.session.reset();
            this.setChanged();
        }
    }

    // ------------------------------------------------------------------
    // BlockEntity
    // ------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items.clear();
        ContainerHelper.loadAllItems(tag, this.items, registries);
    }

    // ------------------------------------------------------------------
    // Container
    // ------------------------------------------------------------------

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, amount);
        if (!result.isEmpty()) {
            this.setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
        this.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        this.items.clear();
    }

    // ------------------------------------------------------------------
    // MenuProvider
    // ------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.forgecraft.forge_anvil");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ForgeAnvilMenu(containerId, inventory, this);
    }

    /** Drops all slots, used when the block is broken. */
    public void dropContents() {
        if (this.level != null) {
            for (int i = 0; i < SIZE; i++) {
                ItemStack stack = this.items.get(i);
                if (!stack.isEmpty()) {
                    Containers.dropItemStack(this.level, this.worldPosition.getX(), this.worldPosition.getY(),
                            this.worldPosition.getZ(), stack);
                }
            }
            this.items.clear();
        }
    }

}