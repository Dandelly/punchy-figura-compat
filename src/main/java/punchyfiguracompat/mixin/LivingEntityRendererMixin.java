package punchyfiguracompat.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import punchyfiguracompat.CompatConfig;
import punchyfiguracompat.FiguraBridge;
import punchyfiguracompat.PunchyBridge;
import punchyfiguracompat.PunchyFiguraCompat;

/**
 * The problem: Figura (preRender) and Punchy Moves (its pose hook) both inject right after
 * {@code model.setupAnim(...)} in LivingEntityRenderer.render. Figura saves the vanilla bones
 * and draws the avatar in that one callback, so if it runs first the avatar gets the bones
 * before Punchy has animated them.
 *
 * The fix: just before setupAnim (ahead of both callbacks) we take Figura's avatar away, so
 * Figura's callback does nothing. Just before getRenderType (after both callbacks, before
 * vanilla draws the model) we hand the avatar back and run Figura's callback ourselves.
 * The order is now always: vanilla pose -> Punchy pose -> Figura.
 */
@Mixin(value = LivingEntityRenderer.class, priority = 1500)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {

    @Shadow protected M model;

    @Unique private Object pfc$heldAvatar;
    @Unique private final Matrix4f pfc$poseBeforeAnim = new Matrix4f();
    @Unique private static long pfc$lastDebug;

    @Inject(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"))
    private void pfc$beforeSetupAnim(T entity, float yaw, float delta, PoseStack stack, MultiBufferSource buffers,
                                     int light, CallbackInfo ci) {
        pfc$heldAvatar = null;
        if (!PunchyFiguraCompat.ACTIVE || !(entity instanceof AbstractClientPlayer)) return;
        if (!CompatConfig.DEFER_FIGURA.get() || !FiguraBridge.usable()) return;

        LivingEntityRenderer<?, ?> self = (LivingEntityRenderer<?, ?>) (Object) this;
        pfc$heldAvatar = FiguraBridge.take(self);
        if (pfc$heldAvatar != null) pfc$poseBeforeAnim.set(stack.last().pose());
    }

    @Inject(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getRenderType(Lnet/minecraft/world/entity/LivingEntity;ZZZ)Lnet/minecraft/client/renderer/RenderType;"),
            cancellable = true)
    private void pfc$deferredFigura(T entity, float yaw, float delta, PoseStack stack, MultiBufferSource buffers,
                                    int light, CallbackInfo ci) {
        Object avatar = pfc$heldAvatar;
        if (avatar == null) return;
        pfc$heldAvatar = null;

        LivingEntityRenderer<?, ?> self = (LivingEntityRenderer<?, ?>) (Object) this;
        FiguraBridge.put(self, avatar);

        // Punchy's whole-body root bone, which Figura has no vanilla part for.
        ModelPart root = PunchyBridge.root(model);
        boolean rootActive = root != null && root.visible && !PunchyBridge.isIdentity(root);
        boolean stackMoved = !pfc$poseBeforeAnim.equals(stack.last().pose(), 1.0E-6f);
        boolean applyRoot = switch (CompatConfig.ROOT_MODE.get()) {
            case ALWAYS -> rootActive;
            case NEVER -> false;
            case AUTO -> rootActive && !stackMoved;
        };

        if (CompatConfig.DEBUG.get() && entity == net.minecraft.client.Minecraft.getInstance().player) {
            long now = System.currentTimeMillis();
            if (now - pfc$lastDebug > 3000) {
                pfc$lastDebug = now;
                PunchyFiguraCompat.LOG.info("deferred Figura render; root={} rootActive={} stackMoved={} applyRoot={}{}",
                        root != null, rootActive, stackMoved, applyRoot,
                        root == null ? "" : String.format(" rot=(%.2f %.2f %.2f) pos=(%.2f %.2f %.2f)",
                                root.xRot, root.yRot, root.zRot, root.x, root.y, root.z));
            }
        }

        if (applyRoot) {
            stack.pushPose();
            root.translateAndRotate(stack);
        }

        CallbackInfo figuraCi = new CallbackInfo("render", true);
        boolean ok = FiguraBridge.preRender(self, entity, yaw, delta, stack, buffers, light, figuraCi);

        if (ok && figuraCi.isCancelled()) {
            // Figura popped one level (ours, if we pushed) and wants vanilla rendering skipped.
            // Leave the stack as Figura would have: vanilla's own push popped as well.
            if (applyRoot) stack.popPose();
            ci.cancel();
            return;
        }
        if (applyRoot) stack.popPose();
    }
}
