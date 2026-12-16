package punchyfiguracompat;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(value = PunchyFiguraCompat.MOD_ID, dist = Dist.CLIENT)
public final class PunchyFiguraCompat {
    public static final String MOD_ID = "punchy_figura_compat";
    public static final Logger LOG = LoggerFactory.getLogger("PunchyFiguraCompat");

    /** True only when both mods are present; every hook is a no-op otherwise. */
    public static boolean ACTIVE = false;

    public PunchyFiguraCompat(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, CompatConfig.SPEC);

        ModList mods = ModList.get();
        boolean figura = mods.isLoaded("figura");
        boolean punchy = mods.isLoaded("punchy_moves");
        ACTIVE = figura && punchy;

        if (ACTIVE) {
            LOG.info("Figura and Punchy Moves found: Figura avatars will be drawn after Punchy's pose.");
            // Look the hooks up early so a mismatch shows in the log at startup.
            modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent e) ->
                    e.enqueueWork(() -> {
                        FiguraBridge.usable();
                        PunchyBridge.root(null);
                    }));
        } else {
            LOG.info("Compat idle (figura={}, punchy_moves={}).", figura, punchy);
        }
    }
}
