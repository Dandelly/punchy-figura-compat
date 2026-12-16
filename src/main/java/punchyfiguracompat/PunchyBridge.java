package punchyfiguracompat;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

import java.lang.reflect.Method;

/**
 * Reads Punchy Moves' whole-body root bone from the player model. Punchy adds it to
 * PlayerModel through the {@code punchymoves.client.render.PlayerModelRoot} interface,
 * method {@code punchymoves$root()}. Only that public interface method is used.
 */
public final class PunchyBridge {
    private static boolean resolved;
    private static Class<?> rootInterface;
    private static Method rootGetter;

    private PunchyBridge() {}

    private static synchronized void resolve() {
        if (resolved) return;
        resolved = true;
        try {
            rootInterface = Class.forName("punchymoves.client.render.PlayerModelRoot");
            rootGetter = rootInterface.getMethod("punchymoves$root");
            PunchyFiguraCompat.LOG.info("Found Punchy root bone accessor.");
        } catch (Throwable t) {
            rootInterface = null;
            rootGetter = null;
            PunchyFiguraCompat.LOG.warn("Punchy root bone not found; whole-body motion will not reach Figura. ({})", t.toString());
        }
    }

    public static ModelPart root(EntityModel<?> model) {
        if (!resolved) resolve();
        if (rootGetter == null || !rootInterface.isInstance(model)) return null;
        try {
            return (ModelPart) rootGetter.invoke(model);
        } catch (Throwable t) {
            rootGetter = null;
            PunchyFiguraCompat.LOG.warn("Reading Punchy root bone failed; disabled.", t);
            return null;
        }
    }

    public static boolean isIdentity(ModelPart p) {
        final float e = 1.0E-5f;
        return Math.abs(p.x) < e && Math.abs(p.y) < e && Math.abs(p.z) < e
                && Math.abs(p.xRot) < e && Math.abs(p.yRot) < e && Math.abs(p.zRot) < e
                && Math.abs(p.xScale - 1) < e && Math.abs(p.yScale - 1) < e && Math.abs(p.zScale - 1) < e;
    }
}
