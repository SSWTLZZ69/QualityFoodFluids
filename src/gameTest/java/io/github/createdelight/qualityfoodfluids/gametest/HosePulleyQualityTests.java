package io.github.createdelight.qualityfoodfluids.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllFluids;
import com.simibubi.create.content.fluids.hosePulley.HosePulleyBlockEntity;
import com.simibubi.create.content.fluids.hosePulley.HosePulleyFluidHandler;
import de.cadentem.quality_food.core.Quality;
import io.github.createdelight.qualityfoodfluids.QualityFoodFluids;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsApi;
import io.github.createdelight.qualityfoodfluids.world.WorldFluidQualityData;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

@GameTestHolder(QualityFoodFluids.MODID)
@PrefixGameTestTemplate(false)
public class HosePulleyQualityTests {
    @GameTest(template = "empty")
    public static void depositUsesTheActualDestination(GameTestHelper helper) {
        try (Pool pool = new Pool(helper)) {
            pool.source(pool.root, Quality.IRON);
            BlockPos target = pool.root.east();
            FluidStack incoming = pool.bucket(Quality.DIAMOND);
            pool.handler.fill(incoming, SIMULATE); // Initialize Create's position queue.
            pool.handler.fill(incoming, SIMULATE);
            helper.assertTrue(!pool.isSource(target), "Simulated deposit placed a source");
            helper.assertTrue(pool.handler.fill(incoming, EXECUTE) == 1000, "Deposit rejected");
            helper.assertTrue(pool.isSource(target), "Expected a new source east of the hose");
            helper.assertTrue(WorldFluidQualityData.getQuality(pool.level, pool.root) == Quality.IRON, "Old source overwritten");
            helper.assertTrue(WorldFluidQualityData.getQuality(pool.level, target) == Quality.DIAMOND, "New source lost its grade");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void incompatibleDrainKeepsSourceAndSuccessfulDrainClearsRecord(GameTestHelper helper) {
        try (Pool pool = new Pool(helper)) {
            pool.prepareDrain();
            FluidStack iron = pool.bucket(Quality.IRON);
            helper.assertTrue(pool.handler.drain(iron, SIMULATE).isEmpty(), "Accepted incompatible preview");
            helper.assertTrue(pool.handler.drain(iron, EXECUTE).isEmpty(), "Returned the wrong grade");
            helper.assertTrue(pool.isSource(pool.root), "Rejected drain deleted the source");
            FluidStack actual = pool.handler.drain(1000, EXECUTE);
            helper.assertTrue(actual.isFluidStackIdentical(pool.bucket(Quality.DIAMOND)), "Incorrect drained stack");
            helper.assertTrue(!pool.isSource(pool.root), "Source still present");
            CompoundTag data = WorldFluidQualityData.get(pool.level).save(new CompoundTag());
            helper.assertTrue(!data.getCompound("entries").contains(Long.toString(pool.root.asLong())), "Orphaned quality in SavedData");
            pool.level.setBlock(pool.root, pool.honey.defaultFluidState().createLegacyBlock(), 2);
            helper.assertTrue(WorldFluidQualityData.getQuality(pool.level, pool.root) == Quality.NONE, "Replacement inherited old grade");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void partialDrainsConserveEachGrade(GameTestHelper helper) {
        for (Quality other : new Quality[]{Quality.DIAMOND, Quality.IRON}) {
            try (Pool pool = new Pool(helper)) {
                pool.source(pool.root.east(), other);
                pool.prepareDrain();
                int diamond = 0;
                int iron = 0;
                for (int i = 0; i < 8; i++) {
                    FluidStack preview = pool.handler.drain(250, SIMULATE);
                    FluidStack drained = pool.handler.drain(250, EXECUTE);
                    helper.assertTrue(preview.isFluidStackIdentical(drained) && drained.getAmount() == 250, "Partial drain " + i);
                    if (QualityFoodFluidsApi.getQuality(drained) == Quality.DIAMOND) {
                        diamond += drained.getAmount();
                    } else if (QualityFoodFluidsApi.getQuality(drained) == Quality.IRON) {
                        iron += drained.getAmount();
                    }
                    pool.pulley.tick();
                }
                helper.assertTrue(diamond == (other == Quality.IRON ? 1000 : 2000) && iron + diamond == 2000, "Lost or mixed grades");
                helper.assertTrue(pool.handler.getInternalTank().isEmpty() && !pool.isSource(pool.root)
                        && !pool.isSource(pool.root.east()), "Duplicated honey");
            }
        }
        helper.succeed();
    }

    private static final class Pool implements AutoCloseable {
        private final ServerLevel level;
        private final BlockPos root;
        private final Fluid honey = AllFluids.HONEY.getSource();
        private final HosePulleyBlockEntity pulley;
        private final HosePulleyFluidHandler handler;

        Pool(GameTestHelper helper) {
            level = helper.getLevel();
            root = helper.absolutePos(new BlockPos(0, 10, 0));
            for (BlockPos pos : poolBounds()) {
                level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
            }
            level.setBlock(root.east(), Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(root.above(3), AllBlocks.HOSE_PULLEY.getDefaultState(), 3);
            pulley = (HosePulleyBlockEntity) level.getBlockEntity(root.above(3));
            CompoundTag saved = pulley.saveWithoutMetadata();
            saved.put("Offset", LerpedFloat.linear().startWithValue(3).writeNBT());
            pulley.load(saved);
            pulley.tick();
            handler = (HosePulleyFluidHandler) pulley.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(IllegalStateException::new);
        }

        private Iterable<BlockPos> poolBounds() {
            return BlockPos.betweenClosed(root.offset(-1, -1, -1), root.offset(2, 0, 1));
        }

        FluidStack bucket(Quality grade) {
            return QualityFoodFluidsApi.withQuality(new FluidStack(honey, 1000), grade);
        }

        void source(BlockPos pos, Quality grade) {
            level.setBlock(pos, honey.defaultFluidState().createLegacyBlock(), 2);
            WorldFluidQualityData.setQuality(level, pos, grade);
        }

        boolean isSource(BlockPos pos) {
            var state = level.getFluidState(pos);
            return state.isSource() && state.getType() == honey;
        }

        void prepareDrain() {
            source(root, Quality.DIAMOND);
            for (int i = 0; i < 10; i++) {
                if (!handler.drain(1000, SIMULATE).isEmpty()) {
                    return;
                }
                pulley.tick();
            }
            throw new IllegalStateException("Hose did not find honey");
        }

        @Override
        public void close() {
            for (BlockPos pos : poolBounds()) {
                WorldFluidQualityData.clear(level, pos);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
            level.setBlock(root.above(3), Blocks.AIR.defaultBlockState(), 3);
        }
    }
}
