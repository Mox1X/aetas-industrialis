package aetasindustrialis;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(AetasIndustrialis.MOD_ID)
public final class AetasIndustrialis {
    public static final String MOD_ID = "aetasindustrialis";

    public AetasIndustrialis(IEventBus modBus) {
        LiquidCapsule.register(modBus);
        MaterialItems.register(modBus);
    }
}
