package com.example.vtp.mixin;

import java.util.Optional;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MerchantOffer.class)
public interface MerchantOfferAccessor {

    @Invoker("<init>")
    static MerchantOffer vtp$createOffer(ItemCost baseCostA,
                                                Optional<ItemCost> costB,
                                                ItemStack result,
                                                int uses,
                                                int maxUses,
                                                boolean rewardExp,
                                                int specialPriceDiff,
                                                int demand,
                                                float priceMultiplier,
                                                int xp) {
        throw new AssertionError("该方法的方法体由 Mixin 在运行时生成");
    }
}