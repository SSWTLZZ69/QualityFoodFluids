package io.github.createdelight.qualityfoodfluids.gametest;

import com.jesz.createdieselgenerators.content.bulk_fermenter.BulkFermenterBlockEntity;
import com.jesz.createdieselgenerators.content.bulk_fermenter.BulkFermentingRecipe;
import de.cadentem.quality_food.core.Quality;
import io.github.createdelight.qualityfoodfluids.QualityFoodFluids;
import io.github.createdelight.qualityfoodfluids.api.QualityFoodFluidsApi;
import io.github.createdelight.qualityfoodfluids.internal.BasinQualityTicketHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;

@GameTestHolder(QualityFoodFluids.MODID)
@PrefixGameTestTemplate(false)
public class BulkFermenterQualityTests {
    @GameTest(template = "empty")
    public static void blockedGradedOutputWaitsForSpaceAndRetiresTickets(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(0, 10, 0));
        var recipeId = ResourceLocation.parse("createdieselgenerators:bulk_fermenting/fermentable");
        var recipe = (BulkFermentingRecipe) level.getRecipeManager().byKey(recipeId).orElseThrow();
        var block = ForgeRegistries.BLOCKS.getValue(ResourceLocation.parse("createdieselgenerators:bulk_fermenter"));
        level.setBlock(pos, block.defaultBlockState(), 3);
        try {
            var machine = (BulkFermenterBlockEntity) level.getBlockEntity(pos);
            var tickets = (BasinQualityTicketHolder) machine;
            var tanks = machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(IllegalStateException::new);
            FluidStack ethanol = recipe.getFluidResults().get(0).copy();
            ethanol.setAmount(500);
            helper.assertTrue(tanks.fill(ethanol.copy(), EXECUTE) == 500, "Cannot seed ethanol");
            for (String id : new String[]{"minecraft:water", "minecraft:lava", "create:honey", "create:chocolate", "createdieselgenerators:plant_oil"}) {
                helper.assertTrue(tanks.fill(bucket(id), EXECUTE) == 1000, "Cannot seed " + id);
            }

            supplyInputs(machine);
            helper.assertTrue(machine.processingTime == -1, "Blocked machine started");
            helper.assertTrue(!recipe.apply(machine, true) && !recipe.apply(machine, false), "Blocked output accepted");
            helper.assertTrue(machine.inventory.getStackInSlot(0).getCount() == 1 && machine.inventory.getStackInSlot(1).getCount() == 1,
                    "Blocked output consumed ingredients");
            helper.assertTrue(tickets.qualityFoodFluids$getTicket() == null, "Rejected preview became an active batch");
            helper.assertTrue(tanks.drain(bucket("createdieselgenerators:plant_oil"), EXECUTE).getAmount() == 1000, "Cannot free a tank");

            var first = tickets.qualityFoodFluids$getTicket();
            helper.assertTrue(first != null && first.quality() == Quality.DIAMOND, "Did not start after a tank became available");
            helper.assertTrue(recipe.apply(machine, true) && tickets.qualityFoodFluids$getTicket() == first, "Matching changed the active ticket");
            finish(helper, machine, recipe, tanks, ethanol, 400);
            supplyInputs(machine);
            var second = tickets.qualityFoodFluids$getTicket();
            helper.assertTrue(second != null && second != first, "Reused last batch's ticket");
            finish(helper, machine, recipe, tanks, ethanol, 800);
            helper.assertTrue(!QualityFoodFluidsApi.hasQuality(recipe.getFluidResults().get(0)), "Mutated the shared recipe");
        } finally {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        helper.succeed();
    }

    private static FluidStack bucket(String id) {
        return new FluidStack(ForgeRegistries.FLUIDS.getValue(ResourceLocation.parse(id)), 1000);
    }

    private static void supplyInputs(BulkFermenterBlockEntity machine) {
        machine.inventory.setStackInSlot(0, QualityFoodFluidsApi.applyItemQuality(new ItemStack(Items.APPLE), Quality.DIAMOND));
        machine.inventory.setStackInSlot(1, new ItemStack(Items.BONE_MEAL));
    }

    private static void finish(GameTestHelper helper, BulkFermenterBlockEntity machine, BulkFermentingRecipe recipe,
                               IFluidHandler tanks, FluidStack ethanol, int gradedAmount) {
        helper.assertTrue(machine.processingTime == recipe.getProcessingDuration(), "Incorrect starting time");
        for (int tick = 0; tick <= recipe.getProcessingDuration(); tick++) {
            machine.tick();
        }
        helper.assertTrue(machine.inventory.getStackInSlot(0).isEmpty() && machine.inventory.getStackInSlot(1).isEmpty(), "Inputs not consumed");
        helper.assertTrue(((BasinQualityTicketHolder) machine).qualityFoodFluids$getTicket() == null, "Successful batch retained its ticket");
        int normal = 0;
        int diamond = 0;
        for (int i = 0; i < tanks.getTanks(); i++) {
            FluidStack fluid = tanks.getFluidInTank(i);
            if (fluid.isFluidEqual(ethanol)) {
                normal += fluid.getAmount();
            } else if (fluid.getFluid() == ethanol.getFluid() && QualityFoodFluidsApi.getQuality(fluid) == Quality.DIAMOND) {
                diamond += fluid.getAmount();
            }
        }
        helper.assertTrue(normal == 500 && diamond == gradedAmount, "Ethanol missing or mixed grades");
    }
}
