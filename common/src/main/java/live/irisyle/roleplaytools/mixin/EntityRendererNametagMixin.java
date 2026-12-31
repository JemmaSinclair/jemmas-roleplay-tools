package live.irisyle.roleplaytools.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import live.irisyle.roleplaytools.character.ClientAnonymousState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client-only mixin on {@link EntityRenderer} that:
 *
 * <ol>
 *   <li>Completely hides nametags of unmet Anonymous Characters when configured to hide nametags.
 *   <li>Blocks player nametags from rendering through solid blocks when {@code
 *       blockNametagsThroughBlocks} is enabled (using a visual raycast so glass remains clear).
 * </ol>
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererNametagMixin<T extends Entity> {

    @Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true)
    private void roleplaytools$filterPlayerNametag(
            T entity,
            Component displayName,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float partialTick,
            CallbackInfo ci) {
        if (!(entity instanceof Player targetPlayer)) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && targetPlayer.getUUID().equals(mc.player.getUUID())) {
            return;
        }

        // 1. Hide nametag completely for unmet anonymous players when configured.
        if (ClientAnonymousState.isAnonymousEnabled()
                && ClientAnonymousState.isHideNametagCompletely()
                && ClientAnonymousState.isUnknownStranger(targetPlayer.getUUID())) {
            ci.cancel();
            return;
        }

        // 2. Block player nametags through solid blocks via visual line-of-sight raycast.
        if (ClientAnonymousState.isBlockNametagsThroughBlocks() && mc.level != null) {
            Vec3 cameraPos = mc.gameRenderer.getMainCamera().getPosition();
            Vec3 targetEyePos = targetPlayer.getEyePosition(partialTick);
            HitResult hit =
                    mc.level.clip(
                            new ClipContext(
                                    cameraPos,
                                    targetEyePos,
                                    ClipContext.Block.VISUAL,
                                    ClipContext.Fluid.NONE,
                                    targetPlayer));
            if (hit.getType() != HitResult.Type.MISS) {
                ci.cancel();
            }
        }
    }
}
