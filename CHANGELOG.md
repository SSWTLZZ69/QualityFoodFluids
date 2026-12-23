# Changelog

## 0.1.7 - 2026-12-23

- Fixed Farmer's Respite kettles and Brewin' And Chewin' kegs consuming graded drink items without adding fluid when pouring into a tank that already contains fluid of a different quality grade.
- Fixed Farmer's Respite kettles and Brewin' And Chewin' kegs losing fluid quality or failing to stack matching graded outputs when extracting into an occupied output slot.
- Fixed Brewin' And Chewin' strict pouring recipes rejecting graded items due to Quality Food NBT.
- Fixed empty Brewin' And Chewin' kegs failing to match graded fluid containers on the `IFluidHandlerItem` pouring path.

## 0.1.6 - 2026-12-13

- Fixed Create hose pulleys losing fluid when drawing different quality grades from the same pool. Placed and drained sources now update quality at the correct position.
- Fixed Fluid Logistics copper basins reusing a previous batch's quality result.
- Fixed Create Diesel Generators bulk fermenters starting without room for the graded output or reusing a completed batch's quality result.
- Fixed stale fluid quality in Jade after switching dimensions or reconnecting.
- Removed a startup warning when Brewin' And Chewin' is absent.
- Updated the network protocol to version 2. Install QFF 0.1.6 on both the server and the client.

## 0.1.5 - 2026-12-08

- Updated the Quality Food compatibility baseline to 2.4.3 and aligned Create basin quality handling with its 2.4 recipe changes.
- Preserved fluid quality when FluidLogistics copper basins output fluids.
- Unified quality transfer and display across fluid containers (`FluidStack`, `FluidUtil`, `FluidBucketWrapper`, `ItemStack`, and `FluidHelper`).
- Improved Jade fluid quality display and JEI subtype/quality compatibility.

## 0.1.4 - 2026-08-15

- Made ordinary drinkable items automatically eligible for Quality Food quality without adding them to the material whitelist.
- Kept potion items excluded from automatic quality eligibility and preserved the Quality Food blacklist.
- Made buckets and fluid containers automatically eligible when their contained fluid is listed as a quality-capable fluid.
- Fixed the bundled milk tag reference so it remains valid when no concrete milk fluid is registered.

## 0.1.3 - 2026-07-12

- Fixed Create fluid placement quality tracking so it only runs after a successful, non-simulated deposit.
- Moved common quality-fluid defaults into the standalone mod, including milk, Create drinks, Farmer's Respite drinks, Brewin' And Chewin' fluids, and supported Create Diesel Generators fluids.

## 0.1.2 - 2026-07-08

- Fixed Jade compatibility so Quality Food Fluids no longer reads Jade's internal fluid-storage payload and does not suppress the normal fluid container display.
- Fixed duplicate JEI subtype registrations when other plugins already handle the same item or fluid.
- Fixed Brewin' And Chewin' keg and Farmer's Respite kettle item-pouring paths so quality from pourable containers is copied into stored fluids.
- Applied keg and kettle produced-fluid quality at the output `FluidStack` creation point.
- Fixed Brewin' And Chewin' keg and Farmer's Respite kettle recipe checks so QFF quality NBT does not prevent matching.

## 0.1.1 - 2026-07-08

- Fixed optional dependency version ranges for mods that do not use semantic versions.
- Kept Create as an optional dependency.

## 0.1.0 - 2026-07-07

Initial release for Minecraft 1.20.1 Forge.

- Added fluid quality storage on `FluidStack` NBT.
- Added placed source-fluid quality storage and bucket pickup/placement transfer.
- Added optional Create integration for drains, spouts, basins, tanks, hose pulleys, pipes, deployers, and sequenced assembly.
- Added quality-aware item and fluid outputs for Create basin recipes.
- Added locked processing tickets to avoid output-blocking quality rerolls.
- Added Jade fluid quality display support.
- Added JEI information for quality-capable fluids.
- Added optional Brewin' And Chewin' keg support.
- Added optional Farmer's Respite kettle support.
- Added optional Create Diesel Generators bulk fermenter support.
