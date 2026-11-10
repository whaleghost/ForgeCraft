package com.forgecraft.client;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import com.forgecraft.ForgeCraft;
import com.forgecraft.entity.TimeTraveler;

public class TimeTravelerRenderer extends MobRenderer<TimeTraveler, PlayerModel<TimeTraveler>> {
    private static final ResourceLocation TEXTURE = ForgeCraft.id("textures/entity/time_traveler.png");

    public TimeTravelerRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(TimeTraveler entity) {
        return TEXTURE;
    }
}
