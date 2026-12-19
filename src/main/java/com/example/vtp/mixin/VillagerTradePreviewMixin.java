package com.example.vtp.mixin;

import java.util.ArrayList;
import java.util.List;

import com.example.vtp.VillagerTradePreviewMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public abstract class VillagerTradePreviewMixin {

    @Unique
    private ResourceKey<VillagerProfession> vtp$trackedProfession;

    @Unique
    private int[] vtp$unlockLevels;

    @Unique
    private int[] vtp$unlockedMaxUses;

    @Unique
    private static final String vtp$NBT_PROFESSION = VillagerTradePreviewMod.MOD_ID + "_profession";
    @Unique
    private static final String vtp$NBT_LEVELS = VillagerTradePreviewMod.MOD_ID + "_unlock_levels";
    @Unique
    private static final String vtp$NBT_MAX_USES = VillagerTradePreviewMod.MOD_ID + "_unlocked_max_uses";

    @Unique
    private MerchantOffers vtp$getOffersField() {
        return ((AbstractVillagerAccessor) this).vtp$getOffersField();
    }

    @Unique
    private void vtp$setOffersField(MerchantOffers offers) {
        ((AbstractVillagerAccessor) this).vtp$setOffersField(offers);
    }

    @Unique
    private void vtp$addOffersFromTradeSet(ServerLevel serverLevel,
                                                  MerchantOffers offers,
                                                  ResourceKey<TradeSet> tradeSetKey) {
        ((AbstractVillagerAccessor) this).vtp$addOffersFromTradeSet(serverLevel, offers, tradeSetKey);
    }

    @Inject(method = "updateTrades", at = @At("HEAD"), cancellable = true)
    private void vtp$previewAllTrades(ServerLevel level, CallbackInfo ci) {
        Villager self = (Villager) (Object) this;
        VillagerData data = self.getVillagerData();
        VillagerProfession profession = data.profession().value();

        ResourceKey<VillagerProfession> professionKey =
                data.profession().unwrapKey().orElse(null);
        if (professionKey == null) {
            return;
        }

        List<ResourceKey<TradeSet>> tradeSets = new ArrayList<>();
        boolean hasAnyTradeSet = false;
        for (int i = VillagerData.MIN_VILLAGER_LEVEL; i <= VillagerData.MAX_VILLAGER_LEVEL; i++) {
            ResourceKey<TradeSet> tradeSetKey = profession.getTrades(i);
            tradeSets.add(tradeSetKey);
            hasAnyTradeSet |= tradeSetKey != null;
        }
        if (!hasAnyTradeSet) {
            return;
        }

        int currentLevel = data.level();

        MerchantOffers offers = this.vtp$getOffersField();
        if (offers == null) {
            offers = new MerchantOffers();
            this.vtp$setOffersField(offers);
        }

        int[] levels = this.vtp$unlockLevels;
        int[] maxUses = this.vtp$unlockedMaxUses;
        boolean tracked = professionKey.equals(this.vtp$trackedProfession)
                && levels != null && maxUses != null
                && levels.length == maxUses.length
                && levels.length == offers.size();

        if (tracked) {
            this.vtp$unlockTrades(offers, levels, maxUses, currentLevel);
            ci.cancel();
            return;
        }

        this.vtp$unlockLevels = null;
        this.vtp$unlockedMaxUses = null;

        int startLevel;
        if (offers.isEmpty()) {
            startLevel = VillagerData.MIN_VILLAGER_LEVEL;
        } else if (this.vtp$trackedProfession != null
                && !professionKey.equals(this.vtp$trackedProfession)) {
            offers.clear();
            startLevel = VillagerData.MIN_VILLAGER_LEVEL;
        } else {
            for (MerchantOffer merchantOffer : offers) {
                this.vtp$recordMeta(currentLevel, merchantOffer.getMaxUses());
            }
            startLevel = currentLevel + 1;
        }

        for (int tradeLevel = startLevel; tradeLevel <= VillagerData.MAX_VILLAGER_LEVEL; tradeLevel++) {
            ResourceKey<TradeSet> tradeSetKey = tradeSets.get(tradeLevel - 1);
            if (tradeSetKey == null) {
                continue;
            }
            int from = offers.size();
            this.vtp$addOffersFromTradeSet(level, offers, tradeSetKey);
            int to = offers.size();
            for (int i = from; i < to; i++) {
                MerchantOffer offer = offers.get(i);
                this.vtp$recordMeta(tradeLevel, offer.getMaxUses());
                if (tradeLevel > currentLevel) {
                    offers.set(i, vtp$lockOffer(offer));
                }
            }
        }

        this.vtp$trackedProfession = professionKey;
        ci.cancel();
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vtp$saveTradeMeta(ValueOutput output, CallbackInfo ci) {
        if (this.vtp$trackedProfession == null
                || this.vtp$unlockLevels == null
                || this.vtp$unlockedMaxUses == null) {
            return;
        }
        output.putString(vtp$NBT_PROFESSION, this.vtp$trackedProfession.identifier().toString());
        output.putIntArray(vtp$NBT_LEVELS, this.vtp$unlockLevels);
        output.putIntArray(vtp$NBT_MAX_USES, this.vtp$unlockedMaxUses);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vtp$loadTradeMeta(ValueInput input, CallbackInfo ci) {
        String professionName = input.getString(vtp$NBT_PROFESSION).orElse(null);
        int[] levels = input.getIntArray(vtp$NBT_LEVELS).orElse(null);
        int[] maxUses = input.getIntArray(vtp$NBT_MAX_USES).orElse(null);
        Identifier identifier = professionName == null ? null : Identifier.tryParse(professionName);
        if (identifier == null || levels == null || maxUses == null || levels.length != maxUses.length) {
            this.vtp$trackedProfession = null;
            this.vtp$unlockLevels = null;
            this.vtp$unlockedMaxUses = null;
            return;
        }
        this.vtp$trackedProfession = ResourceKey.create(Registries.VILLAGER_PROFESSION, identifier);
        this.vtp$unlockLevels = levels;
        this.vtp$unlockedMaxUses = maxUses;
    }

    @Unique
    private void vtp$recordMeta(int unlockLevel, int normalMaxUses) {
        if (this.vtp$unlockLevels == null || this.vtp$unlockedMaxUses == null) {
            this.vtp$unlockLevels = new int[0];
            this.vtp$unlockedMaxUses = new int[0];
        }
        int[] levels = this.vtp$unlockLevels;
        int[] maxUses = this.vtp$unlockedMaxUses;
        this.vtp$unlockLevels = java.util.Arrays.copyOf(levels, levels.length + 1);
        this.vtp$unlockLevels[levels.length] = unlockLevel;
        this.vtp$unlockedMaxUses = java.util.Arrays.copyOf(maxUses, maxUses.length + 1);
        this.vtp$unlockedMaxUses[maxUses.length] = normalMaxUses;
    }

    @Unique
    private static MerchantOffer vtp$lockOffer(MerchantOffer offer) {
        return MerchantOfferAccessor.vtp$createOffer(
                offer.getItemCostA(),
                offer.getItemCostB(),
                offer.getResult(),
                offer.getUses(),
                0,
                offer.shouldRewardExp(),
                offer.getSpecialPriceDiff(),
                offer.getDemand(),
                offer.getPriceMultiplier(),
                offer.getXp());
    }

    @Unique
    private void vtp$unlockTrades(MerchantOffers offers, int[] levels, int[] maxUses, int currentLevel) {
        for (int i = 0; i < levels.length; i++) {
            MerchantOffer offer = offers.get(i);
            if (levels[i] == currentLevel && offer.getMaxUses() == 0 && maxUses[i] > 0) {
                offers.set(i, MerchantOfferAccessor.vtp$createOffer(
                        offer.getItemCostA(),
                        offer.getItemCostB(),
                        offer.getResult(),
                        offer.getUses(),
                        maxUses[i],
                        offer.shouldRewardExp(),
                        offer.getSpecialPriceDiff(),
                        offer.getDemand(),
                        offer.getPriceMultiplier(),
                        offer.getXp()));
            }
        }
    }
}