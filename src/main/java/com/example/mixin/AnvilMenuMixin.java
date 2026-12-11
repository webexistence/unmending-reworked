package com.example.mixin;

import com.example.UnmendingReworked;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {
	@Unique
	private static final Logger LOGGER = UnmendingReworked.LOGGER;

	public AnvilMenuMixin(@Nullable MenuType<?> menuType, int containerId, Inventory inventory, ContainerLevelAccess access, ItemCombinerMenuSlotDefinition itemInputSlots) {
		super(menuType, containerId, inventory, access, itemInputSlots);
	}

	/**
	 * Helper method that determines whether an item is enchanted with Mending.
	 * @param item The item to inspect.
	 * @return True if the item has Mending; False if not.
	 */
	@Unique
    private boolean itemHasMending(ItemStack item) {
		Holder<Enchantment> enchantmentMending = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING);
        return EnchantmentHelper.getItemEnchantmentLevel(enchantmentMending, item) > 0;
    }

	/**
	 * Helper method that effectively determines whether anvil item is a tool by checking if it has durability.
	 * @param item
	 * @return
	 */
	private boolean itemIsValidTool(ItemStack item) {
		return item.isDamageableItem();
	}

	/**
	 * Conditional ensures we only apply mixin logic if only one item is a tool with mending.
	 * This avoids invalid cases, such as combining books.
	 * @param input Item in first anvil slot.
	 * @param addition Item in second anvil slot.
	 * @return True if valid; False if not.
	 */
	private boolean itemsAreValidCombination(ItemStack input, ItemStack addition) {
		if (itemIsValidTool(input) && itemHasMending(input)
				|| itemIsValidTool(addition) && itemHasMending(addition)) {
			return true;
		}
		return false;
	}

	/**
	 * Pre-emptively eliminates the anvil tax when mending is involved in the operation at all.
	 * @param tax Original tax (additional cost) from the anvil math.
	 * @param input Item in first anvil slot.
	 * @param addition Item in second anvil slot.
	 * @return Tax (additional cost) for the anvil operation.
	 */
	@ModifyVariable(
			method = "createResult()V",
			at = @At(value = "STORE", ordinal = 1),
			name = "tax"
	)
	private long removeTax(
			long tax,
			@Local(name = "input") ItemStack input,
			@Local(name = "addition") ItemStack addition
	) {
		if (!itemsAreValidCombination(input, addition)) {
			return tax;
		}
		LOGGER.info("Setting tax to zero (0)");
		return 0;
	}

	/**
	 * Eliminates the accumulative repair cost in the resulting item.
	 * @param ci
	 * @param input Item in first anvil slot.
	 * @param addition Item in second anvil slot.
	 * @param result Resulting item from anvil operation.
	 */
	@Inject(
			method = "createResult()V",
			at = @At(
					value = "INVOKE",
					target = "net/minecraft/world/item/enchantment/EnchantmentHelper.setEnchantments (Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/ItemEnchantments;)V",
			)
	)
    private void resetAccumulativeCost(
			CallbackInfo ci,
			@Local(name = "input") ItemStack input,
			@Local(name = "addition") ItemStack addition,
			@Local(name = "result") ItemStack result
	) {
		if (!itemHasMending(input) && !itemHasMending(addition)) {
			return;
		}
		LOGGER.info("Setting result REPAIR_COST to zero (0)");
		result.set(DataComponents.REPAIR_COST, 0);
	}
}