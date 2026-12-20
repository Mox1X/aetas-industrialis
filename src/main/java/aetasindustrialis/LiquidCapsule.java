package aetasindustrialis;

import java.util.function.Supplier;
import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import net.neoforged.neoforge.transfer.fluid.ItemAccessFluidHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

final class LiquidCapsule extends Item {
    private static final DeferredRegister.DataComponents COMPONENTS =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, AetasIndustrialis.MOD_ID);

    private static final Supplier<DataComponentType<SimpleFluidContent>> CONTENT =
        COMPONENTS.registerComponentType("capsule_fluid", builder -> builder
            .persistent(SimpleFluidContent.CODEC)
            .networkSynchronized(SimpleFluidContent.STREAM_CODEC));

    private static final DeferredRegister<IngredientType<?>> INGREDIENTS =
        DeferredRegister.create(NeoForgeRegistries.INGREDIENT_TYPES, AetasIndustrialis.MOD_ID);

    private static final Supplier<IngredientType<WaterCapsuleIngredient>> WATER_CAPSULE =
        INGREDIENTS.register("water_capsule", () -> new IngredientType<>(MapCodec.unit(WaterCapsuleIngredient.INSTANCE)));

    LiquidCapsule(Properties properties) {
        super(properties.stacksTo(64));
    }

    static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
        INGREDIENTS.register(modBus);
        modBus.addListener(LiquidCapsule::registerCapabilities);
    }

    static boolean hasCreativeVariant(Fluid fluid) {
        return fluid != Fluids.EMPTY && (!(fluid instanceof FlowingFluid flowing) || flowing.getSource() == fluid);
    }

    static ItemStack filledStack(Fluid fluid) {
        var stack = MaterialItems.LIQUID_CAPSULE.get().getDefaultInstance();
        stack.set(CONTENT.get(), SimpleFluidContent.copyOf(new FluidStack(fluid, FluidType.BUCKET_VOLUME)));
        return stack;
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.Fluid.ITEM, (stack, access) -> new CapsuleFluidHandler(access),
            MaterialItems.LIQUID_CAPSULE);
    }

    @Override
    public Component getName(ItemStack stack) {
        var contents = stack.getOrDefault(CONTENT.get(), SimpleFluidContent.EMPTY);
        if (contents.isEmpty()) {
            return super.getName(stack);
        }
        return Component.translatable("item.aetasindustrialis.liquid_capsule.filled",
            contents.getFluidType().getDescription(contents.copy()));
    }

    @Override
    public ItemStackTemplate getCraftingRemainder(ItemInstance instance) {
        var contents = instance.getOrDefault(CONTENT.get(), SimpleFluidContent.EMPTY);
        return contents.isEmpty() ? null : new ItemStackTemplate(this);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        var contents = stack.getOrDefault(CONTENT.get(), SimpleFluidContent.EMPTY);
        boolean empty = contents.isEmpty();
        var hit = getPlayerPOVHitResult(level, player, empty ? ClipContext.Fluid.SOURCE_ONLY : ClipContext.Fluid.NONE);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResult.PASS;
        }

        var pos = hit.getBlockPos();
        var side = hit.getDirection();
        var adjacent = pos.relative(side);
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(adjacent, side, stack)) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return InteractionResult.PASS;
        }

        if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, side, null)) {
            return InteractionResult.SUCCESS_SERVER;
        }

        var access = ItemAccess.forPlayerInteraction(player, hand).oneByOne();
        var handler = new CapsuleFluidHandler(access);
        if (empty) {
            if (!level.getFluidState(pos).isSource() || !(level.getBlockState(pos).getBlock() instanceof BucketPickup)) {
                return InteractionResult.PASS;
            }
            return FluidUtil.tryPickupFluid(handler, player, level, pos, side, null).isEmpty()
                ? InteractionResult.PASS : InteractionResult.SUCCESS_SERVER;
        }

        var state = level.getBlockState(pos);
        var target = state.getBlock() instanceof LiquidBlockContainer container
            && container.canPlaceLiquid(player, level, pos, state, contents.getFluid()) ? pos : adjacent;
        if (!level.mayInteract(player, target)) {
            return InteractionResult.FAIL;
        }
        return FluidUtil.tryPlaceFluid(handler, player, level, target, true, null).isEmpty()
            ? InteractionResult.PASS : InteractionResult.SUCCESS_SERVER;
    }

    private enum WaterCapsuleIngredient implements ICustomIngredient {
        INSTANCE;

        @Override
        public boolean test(ItemStack stack) {
            var contents = stack.getOrDefault(CONTENT.get(), SimpleFluidContent.EMPTY);
            return stack.is(MaterialItems.LIQUID_CAPSULE.get()) && contents.is(Fluids.WATER)
                && contents.getAmount() == FluidType.BUCKET_VOLUME;
        }

        @Override
        public Stream<Holder<Item>> items() {
            return Stream.of(MaterialItems.LIQUID_CAPSULE);
        }

        @Override
        public boolean isSimple() {
            return false;
        }

        @Override
        public IngredientType<?> getType() {
            return WATER_CAPSULE.get();
        }

        @Override
        public SlotDisplay display() {
            var filled = ItemStackTemplate.fromNonEmptyStack(filledStack(Fluids.WATER));
            return new SlotDisplay.WithRemainder(new SlotDisplay.ItemStackSlotDisplay(filled),
                new SlotDisplay.ItemSlotDisplay(MaterialItems.LIQUID_CAPSULE));
        }
    }

    private static final class CapsuleFluidHandler extends ItemAccessFluidHandler {
        CapsuleFluidHandler(ItemAccess access) {
            super(access, CONTENT.get(), FluidType.BUCKET_VOLUME);
        }

        @Override
        protected ItemResource update(ItemResource item, int index, FluidResource fluid, int amount) {
            if (amount == 0) {
                return item.without(component);
            }
            if (amount == capacity) {
                return super.update(item, index, fluid, amount);
            }
            return ItemResource.EMPTY;
        }
    }
}
