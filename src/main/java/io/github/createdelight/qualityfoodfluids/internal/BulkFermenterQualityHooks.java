package io.github.createdelight.qualityfoodfluids.internal;

import net.minecraft.resources.ResourceLocation;

import java.util.Map;

public interface BulkFermenterQualityHooks {
    Map<ResourceLocation, BasinProcessingTicket> qualityFoodFluids$getPreviews();

    void qualityFoodFluids$onFluidOutputsChanged();
}
