package io.github.createdelight.qualityfoodfluids.mixin;

import com.simibubi.create.content.fluids.hosePulley.HosePulleyFluidHandler;
import io.github.createdelight.qualityfoodfluids.api.HosePulleyWorldQualityBridge;
import net.minecraft.core.BlockPos;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(value = HosePulleyFluidHandler.class, remap = false)
public abstract class HosePulleyFluidHandlerMixin {
    // Create has already simulated the next source. Reject incompatible NBT before pullNext
    // removes that source, while still allowing the caller to drain the hose's own buffer.
    @Inject(method = "drainInternal", cancellable = true, locals = LocalCapture.CAPTURE_FAILHARD,
            at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/fluids/transfer/FluidDrainingBehaviour;pullNext(Lnet/minecraft/core/BlockPos;Z)Z"))
    private void qualityFoodFluids$checkSource(int maxDrain, FluidStack requested, FluidAction action,
                                               CallbackInfoReturnable<FluidStack> callback, BlockPos pos, FluidStack source) {
        var tank = ((HosePulleyFluidHandler) (Object) this).getInternalTank();
        if (maxDrain <= 0) {
            callback.setReturnValue(FluidStack.EMPTY);
        } else if (!source.isEmpty() && ((!tank.isEmpty() && !tank.getFluid().isFluidEqual(source))
                || (requested != null && !requested.isFluidEqual(source)))) {
            callback.setReturnValue(tank.drain(maxDrain, action));
        }
    }

    @Inject(method = "fill", at = @At("HEAD"))
    private void qualityFoodFluids$beginDeposit(FluidStack resource, FluidAction action, CallbackInfoReturnable<Integer> callback) {
        HosePulleyWorldQualityBridge.beginDeposit(resource);
    }

    @Inject(method = "fill", at = @At("RETURN"))
    private void qualityFoodFluids$endDeposit(FluidStack resource, FluidAction action, CallbackInfoReturnable<Integer> callback) {
        HosePulleyWorldQualityBridge.endDeposit();
    }
}
