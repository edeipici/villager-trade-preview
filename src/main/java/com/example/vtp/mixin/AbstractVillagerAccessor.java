package com.example.vtp.mixin;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractVillager.class)
public interface AbstractVillagerAccessor {

    @Accessor("offers")
    MerchantOffers vtp$getOffersField();

    @Accessor("offers")
    void vtp$setOffersField(MerchantOffers offers);

    @Invoker("addOffersFromTradeSet")
    void vtp$addOffersFromTradeSet(ServerLevel serverLevel,
                                   MerchantOffers offers,
                                   ResourceKey<TradeSet> tradeSetKey);
}