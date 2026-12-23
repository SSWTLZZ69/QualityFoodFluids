package io.github.createdelight.qualityfoodfluids.mixin;

import de.cadentem.quality_food.core.Quality;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsApi;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsCreateRules;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import umpaz.brewinandchewin.common.block.entity.KegBlockEntity;
import umpaz.brewinandchewin.common.crafting.KegFermentingRecipe;
import umpaz.brewinandchewin.common.crafting.KegPouringRecipe;
import umpaz.brewinandchewin.common.utility.KegRecipeWrapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Mixin(value = KegBlockEntity.class, remap = false)
public abstract class BrewinKegBlockEntityMixin {
    @Shadow
    @Final
    private ItemStackHandler inventory;

    @Shadow
    @Final
    private FluidTank fluidTank;

    @Shadow
    private int fermentTime;

    @Shadow
    private KegRecipeWrapper recipeWrapper;

    @Shadow
    public abstract Optional<KegPouringRecipe> getPouringRecipe(ItemStack stack);

    @Unique
    private Quality qualityFoodFluids$fermentingQuality;

    @Unique
    private FluidStack qualityFoodFluids$extractFluidBefore = FluidStack.EMPTY;

    @Unique
    private ItemStack qualityFoodFluids$extractSourceBefore = ItemStack.EMPTY;

    @Unique
    private ItemStack qualityFoodFluids$pouringOutput = ItemStack.EMPTY;

    @ModifyArg(
            method = "lambda$getMatchingRecipe$4",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fluids/FluidStack;isFluidEqual(Lnet/minecraftforge/fluids/FluidStack;)Z"),
            index = 0
    )
    private FluidStack qualityFoodFluids$ignoreQualityInRecipeMatch(FluidStack stack) {
        return QualityFoodFluidsApi.stripQualityForComparison(stack);
    }

    @ModifyArg(
            method = "lambda$getPouringRecipe$7",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fluids/FluidStack;isFluidEqual(Lnet/minecraftforge/fluids/FluidStack;)Z"),
            index = 0
    )
    private FluidStack qualityFoodFluids$ignoreQualityInPouringRecipeMatch(FluidStack stack) {
        return QualityFoodFluidsApi.stripQualityForComparison(stack);
    }

    @ModifyArg(
            method = "lambda$getPouringRecipe$7",
            at = @At(
                    value = "INVOKE",
                    remap = true,
                    target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameTags(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"
            ),
            index = 1
    )
    private ItemStack qualityFoodFluids$ignoreQualityInStrictPouringMatch(ItemStack stack) {
        return QualityFoodFluidsApi.clearItemQuality(stack);
    }

    @ModifyArg(
            method = "lambda$fluidExtract$5",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraftforge/fluids/FluidStack;isFluidEqual(Lnet/minecraftforge/fluids/FluidStack;)Z"
            ),
            index = 0
    )
    private static FluidStack qualityFoodFluids$ignoreQualityInEmptyTankFluidMatch(FluidStack stack) {
        return QualityFoodFluidsApi.stripQualityForComparison(stack);
    }

    @Inject(method = "processFermenting", at = @At("HEAD"))
    private void qualityFoodFluids$captureFermentingQuality(KegFermentingRecipe recipe, KegBlockEntity keg, CallbackInfoReturnable<Boolean> callback) {
        qualityFoodFluids$fermentingQuality = null;

        if (fermentTime + 1 < recipe.getFermentTime()) {
            return;
        }

        List<ItemStack> consumedItems = new ArrayList<>();
        for (int slot = 0; slot < 4; slot++) {
            consumedItems.add(inventory.getStackInSlot(slot).copy());
        }

        List<FluidStack> consumedFluids = new ArrayList<>();
        FluidStack fluidIngredient = recipe.getFluidIngredient();
        if (fluidIngredient != null && !fluidIngredient.isEmpty()) {
            FluidStack consumedFluid = fluidTank.getFluid().copy();
            consumedFluid.setAmount(fluidIngredient.getAmount());
            consumedFluids.add(consumedFluid);
        }

        qualityFoodFluids$fermentingQuality = QualityFoodFluidsCreateRules.rollBasinQuality(consumedItems, consumedFluids);
    }

    @ModifyArg(
            method = "processFermenting",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/items/ItemStackHandler;insertItem(ILnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;"),
            index = 1
    )
    private ItemStack qualityFoodFluids$applyFermentingItemQuality(ItemStack stack) {
        return qualityFoodFluids$fermentingQuality == null
                ? stack
                : QualityFoodFluidsCreateRules.applyItemOutputQuality(qualityFoodFluids$fermentingQuality, stack);
    }

    @ModifyArg(
            method = "processFermenting",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fluids/capability/templates/FluidTank;setFluid(Lnet/minecraftforge/fluids/FluidStack;)V"),
            index = 0
    )
    private FluidStack qualityFoodFluids$applyFermentingFluidOutputQuality(FluidStack stack) {
        return qualityFoodFluids$fermentingQuality == null
                ? stack
                : QualityFoodFluidsCreateRules.applyFluidOutputQuality(qualityFoodFluids$fermentingQuality, stack);
    }

    @Inject(method = "processFermenting", at = @At("RETURN"))
    private void qualityFoodFluids$clearFermentingQuality(KegFermentingRecipe recipe, KegBlockEntity keg, CallbackInfoReturnable<Boolean> callback) {
        qualityFoodFluids$fermentingQuality = null;
    }

    @Inject(method = "fluidExtract", at = @At("HEAD"), cancellable = true)
    private void qualityFoodFluids$captureFluidExtract(ItemStack stack, int servings, boolean inGui, boolean forceStack, CallbackInfoReturnable<List<ItemStack>> callback) {
        qualityFoodFluids$extractFluidBefore = FluidStack.EMPTY;
        qualityFoodFluids$extractSourceBefore = ItemStack.EMPTY;
        qualityFoodFluids$pouringOutput = ItemStack.EMPTY;

        if (stack.isEmpty()) {
            return;
        }

        qualityFoodFluids$extractFluidBefore = fluidTank.getFluid().copy();
        qualityFoodFluids$extractSourceBefore = stack.copy();

        Optional<KegPouringRecipe> recipeOpt = getPouringRecipe(stack);
        if (recipeOpt.isPresent()) {
            KegPouringRecipe recipe = recipeOpt.get();
            Level level = ((BlockEntity) (Object) this).getLevel();
            ItemStack assembled = level != null
                    ? recipe.assemble(recipeWrapper, level.registryAccess())
                    : recipe.getOutput().copy();

            boolean canExtractOut = ItemStack.isSameItem(stack, recipe.getContainer())
                    && recipe.getAmount() <= fluidTank.getFluidAmount();
            if (canExtractOut && inGui && !inventory.getStackInSlot(5).isEmpty()) {
                canExtractOut = ItemStack.isSameItemSameTags(
                        QualityFoodFluidsCreateRules.applyFillingQuality(qualityFoodFluids$extractFluidBefore, assembled),
                        inventory.getStackInSlot(5)
                );
            }

            if (canExtractOut) {
                qualityFoodFluids$pouringOutput = assembled.copy();
            } else if (!fluidTank.isEmpty()
                    && fluidTank.getFluid().getFluid() == recipe.getRawFluid()
                    && recipe.canFill()) {
                boolean matchesFill = recipe.isStrict()
                        ? ItemStack.isSameItemSameTags(assembled, QualityFoodFluidsApi.clearItemQuality(stack))
                        : ItemStack.isSameItem(stack, assembled);
                if (matchesFill) {
                    FluidStack incoming = QualityFoodFluidsApi.copyContainerQualityToFluid(
                            stack, new FluidStack(recipe.getFluid(stack), recipe.getAmount()));
                    if (!fluidTank.getFluid().isFluidEqual(incoming)) {
                        qualityFoodFluids$extractFluidBefore = FluidStack.EMPTY;
                        qualityFoodFluids$extractSourceBefore = ItemStack.EMPTY;
                        qualityFoodFluids$pouringOutput = ItemStack.EMPTY;
                        callback.setReturnValue(List.of());
                        return;
                    }
                }
            }
        }
    }

    @ModifyArg(
            method = "fluidExtract",
            at = @At(
                    value = "INVOKE",
                    remap = true,
                    target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameTags(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z",
                    ordinal = 0
            ),
            index = 0
    )
    private ItemStack qualityFoodFluids$applyQualityToPouringStackCheck(ItemStack assembledOutput) {
        return QualityFoodFluidsCreateRules.applyFillingQuality(qualityFoodFluids$extractFluidBefore, assembledOutput);
    }

    @ModifyArg(
            method = "fluidExtract",
            at = @At(
                    value = "INVOKE",
                    remap = true,
                    target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameTags(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z",
                    ordinal = 1
            ),
            index = 1
    )
    private ItemStack qualityFoodFluids$ignoreQualityInStrictFillMatch(ItemStack stack) {
        return QualityFoodFluidsApi.clearItemQuality(stack);
    }

    @ModifyArg(
            method = "fluidExtract",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fluids/capability/templates/FluidTank;fill(Lnet/minecraftforge/fluids/FluidStack;Lnet/minecraftforge/fluids/capability/IFluidHandler$FluidAction;)I"),
            index = 0
    )
    private FluidStack qualityFoodFluids$applyContainerQualityToFilledFluid(FluidStack stack) {
        return QualityFoodFluidsApi.copyContainerQualityToFluid(qualityFoodFluids$extractSourceBefore, stack);
    }

    @Inject(method = "fluidExtract", at = @At("RETURN"), cancellable = true)
    private void qualityFoodFluids$applyFluidExtractQuality(ItemStack stack, int servings, boolean inGui, boolean forceStack, CallbackInfoReturnable<List<ItemStack>> callback) {
        try {
            FluidStack current = fluidTank.getFluid();
            int beforeAmount = qualityFoodFluids$extractFluidBefore.getAmount();
            int currentAmount = current.getAmount();

            if (currentAmount < beforeAmount && !qualityFoodFluids$pouringOutput.isEmpty()) {
                List<ItemStack> results = new ArrayList<>(callback.getReturnValue());
                Quality quality = QualityFoodFluidsApi.getQuality(qualityFoodFluids$extractFluidBefore);
                for (int i = 0; i < results.size(); i++) {
                    ItemStack result = results.get(i);
                    if (ItemStack.isSameItem(result, qualityFoodFluids$pouringOutput)) {
                        results.set(i, QualityFoodFluidsCreateRules.applyFillingQuality(quality, result));
                    }
                }
                callback.setReturnValue(results);
            } else if (currentAmount > beforeAmount && !current.isEmpty()) {
                fluidTank.setFluid(QualityFoodFluidsApi.copyContainerQualityToFluid(qualityFoodFluids$extractSourceBefore, current));
            }
        } finally {
            qualityFoodFluids$extractFluidBefore = FluidStack.EMPTY;
            qualityFoodFluids$extractSourceBefore = ItemStack.EMPTY;
            qualityFoodFluids$pouringOutput = ItemStack.EMPTY;
        }
    }
}
