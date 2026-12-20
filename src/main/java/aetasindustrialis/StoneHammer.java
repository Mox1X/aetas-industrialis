package aetasindustrialis;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.jspecify.annotations.Nullable;

final class StoneHammer extends Item {
    StoneHammer(Properties properties) {
        super(properties.durability(64));
    }

    @Override
    public @Nullable ItemStackTemplate getCraftingRemainder(ItemInstance instance) {
        int damage = instance.getOrDefault(DataComponents.DAMAGE, 0) + 1;
        int maxDamage = instance.getOrDefault(DataComponents.MAX_DAMAGE, 0);
        if (damage >= maxDamage) {
            return null;
        }

        ItemStack remainder = switch (instance) {
            case ItemStack stack -> stack.copyWithCount(1);
            case ItemStackTemplate template -> template.withCount(1).create();
            default -> getDefaultInstance();
        };
        remainder.setDamageValue(damage);
        return ItemStackTemplate.fromNonEmptyStack(remainder);
    }
}
