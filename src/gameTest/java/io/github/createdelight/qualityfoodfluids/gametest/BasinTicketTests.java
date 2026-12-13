package io.github.createdelight.qualityfoodfluids.gametest;

import com.simibubi.create.AllFluids;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;
import de.cadentem.quality_food.core.Quality;
import io.github.createdelight.qualityfoodfluids.QualityFoodFluids;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsApi;
import io.github.createdelight.qualityfoodfluids.internal.BasinQualityTicketHolder;
import io.github.createdelight.qualityfoodfluids.internal.BasinRecipeQualityContext;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(QualityFoodFluids.MODID)
@PrefixGameTestTemplate(false)
public class BasinTicketTests {
    @GameTest(template = "empty")
    public static void successfulBatchesRetireTheirOwnTickets(GameTestHelper helper) {
        checkBatches(helper, "create:basin");
        checkBatches(helper, "fluidlogistics:copper_basin");
        helper.succeed();
    }

    private static void checkBatches(GameTestHelper helper, String blockId) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(0, 10, 0));
        var block = ForgeRegistries.BLOCKS.getValue(ResourceLocation.parse(blockId));
        helper.assertTrue(block != null && block != Blocks.AIR, "Missing " + blockId);
        level.setBlock(pos, block.defaultBlockState(), 3);
        try {
            var basin = (BasinBlockEntity) level.getBlockEntity(pos);
            var holder = (BasinQualityTicketHolder) basin;
            var recipe = new ProcessingRecipeBuilder<>(BasinRecipe::new, ResourceLocation.parse("quality_food_fluids:test_honey"))
                    .require(Items.APPLE).output(new FluidStack(AllFluids.HONEY.getSource(), 250)).build();
            basin.getInputInventory().setStackInSlot(0, QualityFoodFluidsApi.applyItemQuality(new ItemStack(Items.APPLE, 2), Quality.DIAMOND));

            for (int batch = 1; batch <= 2; batch++) {
                helper.assertTrue(BasinRecipe.match(basin, recipe), blockId + " did not match");
                var ticket = holder.qualityFoodFluids$getTicket();
                BasinRecipeQualityContext.ensureTicket(basin, recipe);
                helper.assertTrue(ticket != null && ticket == holder.qualityFoodFluids$getTicket(), "Simulation lost its ticket");
                helper.assertTrue(BasinRecipe.apply(basin, recipe), blockId + " failed to commit batch " + batch);
                helper.assertTrue(holder.qualityFoodFluids$getTicket() == null, blockId + " retained ticket after batch " + batch);
                helper.assertTrue(basin.getInputInventory().getStackInSlot(0).getCount() == 2 - batch, "Incorrect input consumption");
            }
            var tanks = basin.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(IllegalStateException::new);
            int amount = 0;
            for (int i = 0; i < tanks.getTanks(); i++) {
                amount += tanks.getFluidInTank(i).getAmount();
            }
            helper.assertTrue(amount == 500, blockId + " did not output both batches");
        } finally {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }
}
