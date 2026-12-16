package punchyfiguracompat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Talks to the members Figura's LivingEntityRendererMixin merges into LivingEntityRenderer:
 * the {@code currentAvatar} field and the {@code preRender} handler (which saves the vanilla
 * pose and draws the avatar). Everything is found by reflection so there is no compile-time
 * dependency on Figura, and any failure just turns the compat off.
 */
public final class FiguraBridge {
    private static final String AVATAR_CLASS = "org.figuramc.figura.avatar.Avatar";

    private static boolean resolved;
    private static boolean usable;
    private static Field avatarField;
    private static Method preRender;

    private FiguraBridge() {}

    public static boolean usable() {
        if (!resolved) resolve();
        return usable;
    }

    private static synchronized void resolve() {
        if (resolved) return;
        try {
            Class<?> c = LivingEntityRenderer.class;
            for (Field f : c.getDeclaredFields()) {
                if (f.getType().getName().equals(AVATAR_CLASS)) {
                    if (avatarField != null) throw new IllegalStateException("several Avatar fields");
                    avatarField = f;
                }
            }
            Method best = null;
            for (Method m : c.getDeclaredMethods()) {
                String n = m.getName();
                if (!(n.equals("preRender") || n.endsWith("$preRender"))) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p.length != 7 || p[0] != LivingEntity.class || p[1] != float.class || p[2] != float.class
                        || p[3] != PoseStack.class || p[4] != MultiBufferSource.class || p[5] != int.class
                        || p[6] != CallbackInfo.class) continue;
                if (best == null || mergedFromFigura(m)) best = m;
            }
            preRender = best;
            if (avatarField == null || preRender == null) {
                throw new IllegalStateException("field=" + avatarField + " preRender=" + preRender);
            }
            avatarField.setAccessible(true);
            preRender.setAccessible(true);
            usable = true;
            PunchyFiguraCompat.LOG.info("Hooked Figura render: {} / {}", avatarField.getName(), preRender.getName());
        } catch (Throwable t) {
            usable = false;
            PunchyFiguraCompat.LOG.error("Could not find Figura's render hook; compat disabled. "
                    + "This Figura version may be unsupported.", t);
        } finally {
            resolved = true;
        }
    }

    private static boolean mergedFromFigura(Method m) {
        for (Annotation a : m.getDeclaredAnnotations()) {
            if (a.toString().contains("figuramc")) return true;
        }
        return false;
    }

    /** Reads Figura's current avatar for this renderer and clears it, so Figura's own preRender skips. */
    public static Object take(LivingEntityRenderer<?, ?> renderer) {
        try {
            Object avatar = avatarField.get(renderer);
            if (avatar != null) avatarField.set(renderer, null);
            return avatar;
        } catch (Throwable t) {
            fail(t);
            return null;
        }
    }

    public static void put(LivingEntityRenderer<?, ?> renderer, Object avatar) {
        try {
            avatarField.set(renderer, avatar);
        } catch (Throwable t) {
            fail(t);
        }
    }

    /** Runs Figura's preRender exactly as Figura would. Returns false if the call failed. */
    public static boolean preRender(LivingEntityRenderer<?, ?> renderer, LivingEntity entity, float yaw, float delta,
                                    PoseStack stack, MultiBufferSource buffers, int light, CallbackInfo ci) {
        try {
            preRender.invoke(renderer, entity, yaw, delta, stack, buffers, light, ci);
            return true;
        } catch (Throwable t) {
            fail(t);
            return false;
        }
    }

    private static void fail(Throwable t) {
        if (usable) {
            usable = false;
            PunchyFiguraCompat.LOG.error("Figura bridge failed; compat disabled for this session.", t);
        }
    }
}
