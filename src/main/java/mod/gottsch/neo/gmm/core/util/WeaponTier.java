package mod.gottsch.neo.gmm.core.util;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.enchantment.Repairable;

/**
 * What a held tool or weapon is made of. 26.1 dropped {@code TieredItem} and {@code Tiers}: a tool is
 * now any item with a tool or weapon component, and its material shows only in the tag of items
 * that repair it, which is what this compares.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public final class WeaponTier {
    private WeaponTier() {}

    /** Whether {@code stack} is a tool or weapon (what 1.21.1 called a tiered item). */
    public static boolean isTiered(ItemStack stack) {
        return stack.has(DataComponents.TOOL) || stack.has(DataComponents.WEAPON);
    }

    /** Whether {@code stack} is a tool or weapon repaired with {@code material}'s items. */
    public static boolean is(ItemStack stack, ToolMaterial material) {
        Repairable repairable = stack.get(DataComponents.REPAIRABLE);
        return isTiered(stack) && repairable != null
                && repairable.items().unwrapKey().map(material.repairItems()::equals).orElse(false);
    }
}
