package com.forgecraft.event;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import com.forgecraft.ForgeCraft;
import com.forgecraft.entity.TimeTraveler;
import com.forgecraft.registry.ModEntities;

/**
 * Dusk spawner for the Time Traveler. Deliberately simple (design 2.5: "pure
 * random wandering"); the pity timer after high rank shatters is future work.
 */
@EventBusSubscriber(modid = ForgeCraft.MOD_ID)
public final class TimeTravelerSpawner {
    private static final int CHECK_INTERVAL = 6000;

    private TimeTravelerSpawner() {
    }

    @SubscribeEvent
    static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        if (level.getGameTime() % CHECK_INTERVAL != 0) {
            return;
        }
        long time = level.getDayTime() % 24000L;
        if (time < 12000L || time > 14000L) {
            return;
        }
        ServerPlayer player = level.getRandomPlayer();
        if (player == null) {
            return;
        }
        List<TimeTraveler> nearby = level.getEntitiesOfClass(TimeTraveler.class, player.getBoundingBox().inflate(96.0D));
        if (!nearby.isEmpty()) {
            return;
        }
        RandomSource random = level.random;
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double distance = 16.0D + random.nextDouble() * 16.0D;
        int x = (int) Math.round(player.getX() + Math.cos(angle) * distance);
        int z = (int) Math.round(player.getZ() + Math.sin(angle) * distance);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        TimeTraveler traveler = ModEntities.TIME_TRAVELER.get().create(level);
        if (traveler == null) {
            return;
        }
        traveler.moveTo(x + 0.5D, y, z + 0.5D, random.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(traveler) || !level.getBlockState(pos.below()).isSolid()) {
            traveler.discard();
            return;
        }
        traveler.setPersistenceRequired();
        level.addFreshEntity(traveler);
        ForgeCraft.LOGGER.debug("Time Traveler appeared at {}", pos);
    }
}
