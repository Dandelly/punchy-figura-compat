package punchyfiguracompat;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class CompatConfig {
    public enum RootMode { AUTO, ALWAYS, NEVER }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue DEFER_FIGURA;
    public static final ModConfigSpec.EnumValue<RootMode> ROOT_MODE;
    public static final ModConfigSpec.BooleanValue DEBUG;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        DEFER_FIGURA = b
                .comment("Draw the Figura avatar after Punchy Moves has posed the player.",
                         "Without this, which mod runs first depends on load order, and the",
                         "avatar can be drawn with un-animated bones.")
                .define("deferFiguraRender", true);

        ROOT_MODE = b
                .comment("Punchy's whole-body 'root' bone (swim tilt, leaning, riding) has no",
                         "vanilla part, so Figura never sees it. This applies it to the avatar.",
                         "AUTO: apply it unless Punchy already moved the render matrix itself.",
                         "ALWAYS / NEVER: force it on or off (use if the avatar double-tilts or stays upright).")
                .defineEnum("punchyRootTransform", RootMode.AUTO);

        DEBUG = b
                .comment("Log what the compat does every few seconds (for troubleshooting).")
                .define("debugLog", false);

        SPEC = b.build();
    }

    private CompatConfig() {}
}
