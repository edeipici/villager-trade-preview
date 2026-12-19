package com.example.vtp.mixin;

import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Villager.class)
public abstract class VillagerRestockFixMixin {

    @Inject(method = "needsToRestock", at = @At("HEAD"), cancellable = true)
    private void vtp$ignoreLockedOffers(CallbackInfoReturnable<Boolean> cir) {
        MerchantOffers offers = ((Villager) (Object) this).getOffers();
        if (offers == null) {
            cir.setReturnValue(false);
            return;
        }
        for (MerchantOffer offer : offers) {
            if (offer.getMaxUses() != 0 && offer.needsRestock()) {
                cir.setReturnValue(true);
                return;
            }
        }
        cir.setReturnValue(false);
    }
}