package com.example.mixin;

import com.example.UnmendingReworked;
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
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin extends ItemCombinerMenu {
	@Unique
	private static final Logger LOGGER = UnmendingReworked.LOGGER;

	//@Shadow
	//protected Player player;

	public AnvilMenuMixin(@Nullable MenuType<?> menuType, int containerId, Inventory inventory, ContainerLevelAccess access, ItemCombinerMenuSlotDefinition itemInputSlots) {
		super(menuType, containerId, inventory, access, itemInputSlots);
	}

	@Unique
    private boolean itemHasMending(ItemStack item) {
		Holder<Enchantment> enchantmentMending = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING);
        return EnchantmentHelper.getItemEnchantmentLevel(enchantmentMending, item) > 0;
    }

	//@Inject(
	//		method = "createResult()V",
	//		at = @At(
	//				value = "INVOKE",
	//				target = "net/minecraft/world/item/enchantment/EnchantmentHelper.getEnchantmentsForCrafting (Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;",
	//				shift = At.Shift.AFTER
	//		)
	//)
	//private void removeExtraCostA(
	//		CallbackInfo info,
	//		@Local(name = "input") ItemStack input,
	//		@Local(name = "addition") ItemStack addition//,
	//		//@Local(name = "tax") long tax
	//) {
	//	if (!input.isDamageableItem()) {
	//		return;
	//	}
	//	if (!itemHasMending(input) && !itemHasMending(addition)) {
	//		return;
	//	}
	//	input.set(DataComponents.REPAIR_COST, repairCost);
	//}

	//@ModifyArg(
	//		method = "createResult",
	//		at = @At(
	//				value = "INVOKE",
	//				target = "net/minecraft/world/item/ItemStack.getOrDefault (Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;",
	//				ordinal = 0
	//		),
	//		index = 0
	//)
	//private DataComponentType removeExtraCost(
	//		DataComponentType original,
	//		@Local(name = "input") ItemStack input
	//) {
	//	if (!input.isDamageableItem()) {
	//		return original;
	//	}
	//	if (getItemMendingLevel(input) == 0) {
	//		return original;
	//	}

	//	return;
	//}

	@ModifyVariable(
			method = "createResult()V",
			at = @At(value = "STORE", ordinal = 1),
			name = "tax"
	)
	private long removeTax(
			long tax,
			@Local(name = "input") ItemStack input,
			@Local(name = "addition") ItemStack addition
	){
		if (!input.isDamageableItem()) {
			return tax;
		}
		if (!itemHasMending(input) && !itemHasMending(addition)) {
			return tax;
		}
		LOGGER.info("Setting tax to zero (0)");
		return 0;
	}

	@Inject(
			method = "createResult()V",
			at = @At(
					value = "INVOKE",
					target = "net/minecraft/world/item/enchantment/EnchantmentHelper.setEnchantments (Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/enchantment/ItemEnchantments;)V",
					shift = At.Shift.AFTER
			)
	)
    private void resetAccumulativeCost(
			CallbackInfo ci,
			@Local(name = "input") ItemStack input,
			@Local(name = "addition") ItemStack addition,
			@Local(name = "result") ItemStack result
	) {
		LOGGER.info("Setting REPAIR_COST to zero (0)");
		result.set(DataComponents.REPAIR_COST, 0);
	}
}