package com.forgecraft.client;

import com.forgecraft.block.BrickFurnaceBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * 砖炉炉沿上那件回火件。
 *
 * <p>只画表现：真正的存储是炉门的回火格（{@code BrickFurnaceMenu.SLOT_TEMPER}），
 * 这里把同一件平放在炉口的砖沿上，让玩家一眼看见“炉边有一件”。
 * 不按火候染色——回火不分料、也不看颜色（docs/锻打与强化.md §3.4）。
 *
 * <p>位置、缩放与朝向是视觉，进游戏调；这里只保证它顺着北沿躺下、压在砖上，不伸进炉口。
 */
public class BrickFurnaceRenderer implements BlockEntityRenderer<BrickFurnaceBlockEntity> {
    /** 炉沿上的落点：北沿中线，平放；刃身与炉沿平行，整件压在砖沿上。 */
    private static final float RIM_X = 0.5F;
    private static final float RIM_Y = 9.0F / 16.0F + 0.01F;
    private static final float RIM_Z = 1.5F / 16.0F;
    private static final float SCALE = 0.45F;
    /** 剑刃贴图是对角线，平面里再转 45° 才顺沿；角度不对就改这个数。 */
    private static final float RIM_SPIN = 45.0F;

    public BrickFurnaceRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(BrickFurnaceBlockEntity furnace, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        ItemStack stack = furnace.getTemperingStack();
        if (stack.isEmpty()) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(RIM_X, RIM_Y, RIM_Z);
        // 先平放，再在件自己的平面里转到顺沿——ZP 是平面内转，YP 会把件立起来。
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(RIM_SPIN));
        poseStack.scale(SCALE, SCALE, SCALE);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED,
                packedLight, packedOverlay, poseStack, bufferSource, furnace.getLevel(), 0);
        poseStack.popPose();
    }
}
