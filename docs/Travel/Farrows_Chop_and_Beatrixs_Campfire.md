# Farrow's Chop and Beatrix's Campfire

For the player walkthrough and trade rules, see [Farrow's Chop](../Teleportation/Farrows_Chop.md).

_Smells like home. Costs like nostalgia._

## Beatrix vendor availability

The [food vendor profile](../../src/main/resources/data/cosmicdungeon/vendor_profiles/d1/food_vendor.json) offers raw food and Raw Farrow's Chop. Its default base price is 2,000 Trace for a Raw Chop, with a 1,600 Trace buyback for the owner's unpowered Raw Chop. Check `all_vendors_prices.config` for server overrides. The one-Chop rule limits concurrent ownership. Players obtain a bound cooked Chop by taking the trip.

## Campfire compatibility

Any lit campfire qualifies, including Beatrix's Campfire. The special block uses the vanilla campfire block entity for placement, lighting, waterlogging, smoke, ordinary cooking and chunk reloads. The Raw Chop uses a separate timed interaction. In `CosmicDungeon.config`, `chopCookTicks` defaults to 80 ticks and `chopCookRange` defaults to six blocks. Leaving range, changing hands, changing dimensions or dying interrupts the attempt.

## Destination and inventory checks

- **Departure.** The server checks Village access, a player's active Dungeon 1 instance, ownership, a lit fire and a free ordinary slot for the return Chop in the outside inventory. An older Chop in that inventory blocks departure.
- **Village landing.** The server looks up `main_village`, then `village`, then `Main Village`. A resolved destination still needs a safe landing. See [rift destinations](../Rifts/Rift_System_Guide.md) to inspect or move the landing point.
- **Return.** The server stores the owner's run, dimension, exact position and facing, plus the campfire coordinates. The run must still be active and contain the player and dimension. The original landing block must be safe, the campfire must still exist and the player's separated inventory must be available.

## Inspect a legacy Chop

An in-game Developer can run `/d1 chop inspect <owner>` for an online player. For an eligible orphaned stack, `/d1 chop preview <owner> <slot>` accepts an ordinary inventory index from 0 to 35. Review the proposed conversion carefully. Applying it with `/d1 chop apply <token>` removes the old return coordinates and produces one owner-bound Raw Chop.

Keep the player's position, inventory and Ender Chest unchanged during review. Preserve the complete save and recovery records if the player has duplicates, conflicting ownership or an unresolved trip. The preview does not authorize deleting stored inventories or granting a replacement Chop.
