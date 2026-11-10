package com.forgecraft.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.forgecraft.ForgeCraft;
import com.forgecraft.entity.TimeTraveler;

@EventBusSubscriber(modid = ForgeCraft.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModEntities {
    private ModEntities() {
    }

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, ForgeCraft.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<TimeTraveler>> TIME_TRAVELER =
            ENTITY_TYPES.register("time_traveler", () -> EntityType.Builder
                    .of(TimeTraveler::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build("time_traveler"));

    @SubscribeEvent
    static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(TIME_TRAVELER.get(), TimeTraveler.createAttributes().build());
    }

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        ENTITY_TYPES.register(bus);
    }
}
