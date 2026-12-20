package aetasindustrialis;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

final class MaterialItems {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AetasIndustrialis.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AetasIndustrialis.MOD_ID);
    private static final DeferredItem<StoneHammer> STONE_HAMMER =
        ITEMS.registerItem("stone_hammer", StoneHammer::new);
    static final DeferredItem<LiquidCapsule> LIQUID_CAPSULE =
        ITEMS.registerItem("liquid_capsule", LiquidCapsule::new);
    private static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AetasIndustrialis.MOD_ID);

    private MaterialItems() {
    }

    static void register(IEventBus modBus) {
        registerMaterials();
        registerCompounds();
        registerLiquidCapsules();

        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
    }

    private static void registerMaterials() {
        var catalog = loadCatalog("/aetasindustrialis/material_items.txt");
        var items = catalog.stream().map(ITEMS::registerSimpleItem).toList();
        var ores = catalog.stream()
            .filter(id -> id.startsWith("raw_"))
            .map(id -> id.substring("raw_".length()) + "_ore")
            .map(id -> {
                var block = BLOCKS.registerSimpleBlock(id, properties -> properties
                    .mapColor(MapColor.STONE)
                    .strength(3.0F, 4.5F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops());
                return ITEMS.registerSimpleBlockItem(id, block);
            })
            .toList();

        TABS.register("materials", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + AetasIndustrialis.MOD_ID + ".materials"))
            .icon(() -> items.getFirst().get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                items.forEach(item -> output.accept(item.get()));
                ores.forEach(item -> output.accept(item.get()));
                output.accept(STONE_HAMMER.get());
            })
            .build());
    }

    private static void registerCompounds() {
        var compounds = loadCatalog("/aetasindustrialis/compound_items.txt").stream()
            .map(ITEMS::registerSimpleItem)
            .toList();

        TABS.register("compounds", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + AetasIndustrialis.MOD_ID + ".compounds"))
            .icon(() -> compounds.getFirst().get().getDefaultInstance())
            .displayItems((parameters, output) -> compounds.forEach(item -> output.accept(item.get())))
            .build());
    }

    private static void registerLiquidCapsules() {
        TABS.register("liquid_capsules", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + AetasIndustrialis.MOD_ID + ".liquid_capsules"))
            .icon(() -> LiquidCapsule.filledStack(Fluids.WATER))
            .displayItems((parameters, output) -> {
                output.accept(LIQUID_CAPSULE.get());
                BuiltInRegistries.FLUID.stream()
                    .filter(LiquidCapsule::hasCreativeVariant)
                    .map(LiquidCapsule::filledStack)
                    .forEach(output::accept);
            })
            .build());
    }

    private static List<String> loadCatalog(String catalogPath) {
        var stream = MaterialItems.class.getResourceAsStream(catalogPath);
        if (stream == null) {
            throw new IllegalStateException("Missing material item catalog: " + catalogPath);
        }

        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            return reader.lines().toList();
        } catch (IOException exception) {
            throw new UncheckedIOException("Unable to read material item catalog: " + catalogPath, exception);
        }
    }
}
