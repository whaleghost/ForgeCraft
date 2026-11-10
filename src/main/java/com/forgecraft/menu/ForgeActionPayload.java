package com.forgecraft.menu;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import com.forgecraft.ForgeCraft;

/**
 * Client -> server button press for the forge anvil GUI.
 *
 * @param containerId the open menu id, used as a sanity check
 * @param action      one of {@link com.forgecraft.forge.ForgeActions}
 * @param value       action payload (strike marker, mark index, ...)
 */
public record ForgeActionPayload(int containerId, int action, int value) implements CustomPacketPayload {
    public static final Type<ForgeActionPayload> TYPE = new Type<>(ForgeCraft.id("forge_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ForgeActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ForgeActionPayload::containerId,
            ByteBufCodecs.VAR_INT, ForgeActionPayload::action,
            ByteBufCodecs.VAR_INT, ForgeActionPayload::value,
            ForgeActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ForgeActionPayload payload, IPayloadContext context) {
        if (context.player().containerMenu instanceof ForgeAnvilMenu menu && menu.containerId == payload.containerId()) {
            menu.handleAction(payload.action(), payload.value());
        }
    }
}
