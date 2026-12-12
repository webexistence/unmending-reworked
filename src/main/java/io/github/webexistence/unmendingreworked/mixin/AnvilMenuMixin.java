package io.github.webexistence.unmendingreworked.mixin;

import io.github.webexistence.unmendingreworked.UnmendingReworked;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {
    @Unique
    private static final Logger LOGGER = UnmendingReworked.LOGGER;

    public AnvilMenuMixin(@Nullable MenuType<?> menuType, int containerId, Inventory inventory, ContainerLevelAccess access, ItemCombinerMenuSlotDefinition itemInputSlots) {
        super(menuType, containerId, inventory, access, itemInputSlots);
    }

    /**
     * Helper method that determines whether an item is enchanted with Mending. Works on both tools and books.
     * @param item The item to inspect.
     * @return True if 'item' has Mending; False if not.
     */
    @Unique
    private boolean itemHasMending(ItemStack item) {
        Holder<Enchantment> enchantmentMending = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING);

        // "Active" -> only works on tools with active enchantments
        int enchantmentActiveMendingLevel = EnchantmentHelper.getItemEnchantmentLevel(enchantmentMending, item);
        // "Stored" -> only works on books with stored enchantments (or anvil result item)
        int enchantmentStoredMendingLevel = EnchantmentHelper.getEnchantmentsForCrafting(item).getLevel(enchantmentMending);

        LOGGER.debug("#### item name: {}", item.getDisplayName());
        LOGGER.debug("enchantmentActiveMendingLevel: {}", enchantmentActiveMendingLevel);
        LOGGER.debug("enchantmentStoredMendingLevel: {}", enchantmentStoredMendingLevel);

        return enchantmentActiveMendingLevel > 0 || enchantmentStoredMendingLevel > 0;
    }

    /**
     * Helper method that effectively determines whether anvil item is a tool by checking if it has durability.
     * @param item The item to inspect.
     * @return True if 'item' is a valid tool; False if not.
     */
    @Unique
    private boolean itemIsValidTool(ItemStack item) {
        return item.isDamageableItem();
    }

    /**
     * Conditional ensures we only apply mixin logic in desired scenario:
     * - if at least one item has mending AND only one item is a valid tool
     * This avoids undesired cases, such as combining books.
     * @param input Item in first anvil slot.
     * @param addition Item in second anvil slot.
     * @return True if valid; False if not.
     */
    @Unique
    private boolean itemsAreValidCombination(ItemStack input, ItemStack addition) {
        return (itemHasMending(input) || itemHasMending(addition))
                && (itemIsValidTool(input) || itemIsValidTool(addition));
    }

    /**
     * Eliminates the accumulative repair cost in the input item; a special case.
     * Special case: player already has a mending tool with accumulated repair cost.
     * @param ci CallbackInfo
     * @param input Item in first anvil slot.
     */
    @Inject(
            method = "createResult()V",
            at = @At(
                    value = "INVOKE",
                    target = "net/minecraft/world/item/enchantment/EnchantmentHelper.getEnchantmentsForCrafting (Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;"
            )
    )
    private void resetAccumulativeCostInput(
            CallbackInfo ci,
            @Local(name = "input") ItemStack input
    ) {
        if (itemHasMending(input) && input.getOrDefault(DataComponents.REPAIR_COST, 0) != 0) {
            LOGGER.debug("Detected input item with mending and accumulated repair cost; setting input REPAIR_COST to zero (0)");
            input.set(DataComponents.REPAIR_COST, 0);
        }
    }

    /**
     * Eliminates the accumulative repair cost in the resulting item.
     * @param ci CallbackInfo
     * @param result Resulting item from anvil operation.
     */
    @Inject(
            method = "createResult()V",
            at = @At(
                    value = "INVOKE",
                    target = "net/minecraft/world/item/enchantment/EnchantmentHelper.setEnchantments (Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/ItemEnchantments;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void resetAccumulativeCostResult(
            CallbackInfo ci,
            @Local(name = "result") ItemStack result
    ) {
        if (!itemHasMending(result) || !itemIsValidTool(result)) {
            return;
        }
        LOGGER.debug("Detected result item with mending; setting result REPAIR_COST to zero (0)");
        result.set(DataComponents.REPAIR_COST, 0);
    }
}