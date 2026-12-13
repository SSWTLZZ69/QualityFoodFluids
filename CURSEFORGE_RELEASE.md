# Quality Food Fluids 0.1.6

Quality Food Fluids is a Forge 1.20.1 addon for Quality Food. It lets datapack-selected fluids carry Quality Food quality through containers, placed source blocks, and optional processing-machine integrations.

## 0.1.6 Changes

- Fixed Create hose pulleys losing fluid when drawing different quality grades from the same pool. Placed and drained sources now update quality at the correct position.
- Fixed Fluid Logistics copper basins reusing a previous batch's quality result.
- Fixed Create Diesel Generators bulk fermenters starting without room for the graded output or reusing a completed batch's quality result.
- Fixed stale fluid quality in Jade after switching dimensions or reconnecting.
- Removed a startup warning when Brewin' And Chewin' is absent.
- Updated the network protocol to version 2. Install QFF 0.1.6 on both the server and the client.

## Highlights

- Fluids can store Quality Food quality on `FluidStack` NBT.
- Placeable source fluids can keep quality in the world.
- Create drains, spouts, basins, tanks, hose pulleys, pipes, deployers, and sequenced assembly preserve or use quality when Create is installed.
- Item and fluid inputs can both affect qualified item and fluid outputs.
- Machine runs lock their quality result when processing starts, preventing blocked-output reroll exploits.
- Jade and JEI integration are included when those mods are installed.
- Optional compat is included for Brewin' And Chewin', Farmer's Respite, and Create Diesel Generators bulk fermenting.
- Common food and drink fluids are included by default and can still be extended or overridden with datapack tags.

## Required Dependencies

- Forge 47+
- Quality Food 2.4.3+

## Optional Integrations

- Create 6.0.8+
- Fluid Logistics
- Jade
- JEI
- Brewin' And Chewin'
- Farmer's Respite
- Create Diesel Generators

## Pack Configuration

Extend the `quality_food_fluids:quality_fluids` and `quality_food_fluids:world_quality_fluids` tags to support additional pack fluids. Use `quality_food_fluids:clear_quality_fluids` to force specific fluids to discard carried quality.
