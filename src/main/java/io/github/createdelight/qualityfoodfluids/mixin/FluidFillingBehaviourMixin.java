package io.github.createdelight.qualityfoodfluids.mixin;

import com.simibubi.create.content.fluids.transfer.FluidFillingBehaviour;
import io.github.createdelight.qualityfoodfluids.api.HosePulleyWorldQualityBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = FluidFillingBehaviour.class, remap = false)
public abstract class FluidFillingBehaviourMixin {
    // Create can place far from the hose root, or report success without placing a block.
    @Redirect(method = "tryDeposit", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean qualityFoodFluids$placeSource(Level level, BlockPos pos, BlockState state, int flags) {
        boolean placed = level.setBlock(pos, state, flags);
        if (placed && level.getFluidState(pos).isSource()) {
            HosePulleyWorldQualityBridge.handlePlacedSource(level, pos);
        }
        return placed;
    }
}
