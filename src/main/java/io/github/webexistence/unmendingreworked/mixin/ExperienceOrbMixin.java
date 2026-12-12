package io.github.webexistence.unmendingreworked.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {
    /**
     * Effectively disables the method that repairs player gear with experience orbs.
     * @param player ServerPlayer object from original method argument.
     * @param amount int XP amount from original method argument.
     * @param cir CallbackInfoReturnable (cancellable)
     */
    @Inject(
            method = "repairPlayerItems",
            at = @At("HEAD"),
            cancellable = true
    )
    private void preventExperienceRepair(ServerPlayer player, int amount, CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(amount);
    }
}
