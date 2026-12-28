# Varied Commodities for 1.20.1

An unofficial port of **Varied Commodities** by **Noppes** to Minecraft Forge 1.20.1.

The original mod stopped at 1.12.2 and its source code was never published, so this port was rebuilt from scratch, block by block and item by item. The goal is to keep it as close to the original as possible. The few places where it's different are listed below.

All the credit for the mod itself — the ideas, textures, models and sounds — goes to Noppes. The original mod page is [kodevelopment.nl](http://www.kodevelopment.nl/minecraft/varied-commodities).

**About this version:** this continues [muxi114514's port](https://github.com/muxi114514/VariedCommodities-1.20.1) from its released 1.2 (the upstream repo's source is older than that release, so the first commit here brings it up to 1.2, checked against the released jar's bytecode). Versions go on from there, starting at 1.3.0. Everything that isn't in the original is listed under *What's different* and *New*; muxi is welcome to take any of it upstream.

## What's in it

Pretty much everything from the 1.12.2 version:

- **Furniture**: tables that join together, chairs and stools you can sit on, couches that connect and can be dyed, shelves, beams, crates, barrels, weapon racks, pedestals that show off an item, banners, tall lamps, lamps, candles, campfires, signs, big signs and tombstones you can write on, a book stand, crystal blocks and blood splatters
- **Carpentry bench**: a 4×4 crafting table. Most VC recipes need it
- **Weapons**: a huge pile of them (swords, daggers, spears, battleaxes, glaives, halberds, scythes and more) in materials from wood and stone up to bronze, emerald, demonic, frost and mithril. Daggers can be flipped to a reverse grip in the crafting grid
- **Ranged stuff**: guns, a musket, a machine gun, a crossbow, magic staffs, elemental staffs, kunai, shuriken, a slingshot and the Holy Hand Grenade
- **Armor**, musical instruments, coins, gems, ingots and a recipe book

## What's different from the original

- **Furniture is a lot lighter on your FPS.** The original drew every piece of furniture with a custom renderer every frame, which is why big builds used to lag. Here almost all of it is a normal block model, and only things that actually show an item (pedestals, weapon racks, banners, etc.) still need a renderer.
- **No trading block.** It was left out on purpose.
- **The carpentry bench only makes its own recipes** (1.5.3). In the original it was also a full crafting table, which let players craft items that other mods lock on the crafting table.
- **No tracking.** The original sent the server's address to the author's website whenever a player joined. That part is gone.
- **Enchantments are off by default.** The four VC enchantments only work on VC guns and staffs, so having them on just clutters the enchanting table for everyone. You can turn them on in the config (needs a restart).
- **Most recipes are off by default.** Only the carpentry bench and the crates are enabled out of the box, since this is mostly a decoration mod. Every recipe has its own on/off switch in the config.
- **Chairs don't leave junk behind.** Logging out while sitting no longer leaves invisible seat entities stuck in the world.
- **The book stand works like a shelf for one book.** Put a book in, take it out, or read a written book right there. It doesn't open an editor in place like the original did.
- **Big signs and tombstones lock after the first write** in survival, and the lock now actually survives a reload. Creative mode can still edit them.
- **JEI support is built in.** Back on 1.12 you needed a separate mod for it.
- **Weapons, armor and shields can be repaired.** The original set no repair items, so nothing from VC could be fixed in an anvil (or reforged by mods that use the repair item). Each material now repairs with what its recipe uses: planks for wood, stone, iron and gold ingots, diamonds, emeralds, bronze ingots (`forge:ingots/bronze`), demonic and mithril ingots, packed ice for frost. Shields and armor go by the material in their id, so demonic armor takes demonic ingots rather than the diamonds of the vanilla armor material it's built on. The NPC-only shields and costume armor stay as they were.
- **The leather skirt is leather coloured.** It used vanilla's grey leather texture without the leather tint (since 1.14 only dyeable items get it), so it looked like metal. It's dyeable again like on 1.12, and the paper crown's and skirt's icons are tinted too.

## New: crate upgrades

This one isn't from the original mod. You can upgrade a crate in place and keep everything inside it:

| Tier | Slots | Material |
|---|---|---|
| Wooden crate | 54 | – |
| Copper crate | 63 | Copper Block |
| Iron crate | 81 | Iron Block |
| Gold crate | 99 | Gold Block |
| Diamond crate | 108 | Diamond Block |
| Crystal crate | 108 | Glass |
| Obsidian crate | 108 | Obsidian |

Sneak and right-click a crate while holding the material. You can skip tiers (wood straight to diamond is fine), but you can't go back down. By default it costs 4 of the material, and you can change that in the config. The tiers line up with the chests of Iron Chests: crystal and obsidian are two end tiers the size of diamond, crystal is see-through glass and the obsidian crate is blast proof. Upgraded crates have enchanting-table glyphs around their frame. Barrels can't be upgraded.

There's also a one-slot **dirt crate**. It has no recipe and isn't an upgrade, so a modpack can hand it out as a joke reward.

**With Iron Chests installed, its upgrade items work on crates too**, tier for tier, like on its chests (no sneaking needed): a Wood to Iron upgrade turns a wooden crate into an iron crate, Diamond to Obsidian a diamond crate into an obsidian crate, and so on. The crate has to be exactly the upgrade's "from" tier, keeps its contents and facing, and the upgrade is used up (not in creative). Iron Chests isn't required; `ironChestsUpgrades` in the config turns this off, separately from the material upgrades.

Other mods can upgrade a crate from one exact tier to another with `StorageUpgrades.upgradeInPlace(level, pos, from, to)`, for example to make their own upgrade items work on crates. The netherite crate was removed; one left in an old world turns into an obsidian crate (its first 108 slots are kept).

## Config

Everything is in `config/variedcommodities-common.toml`: enchantments, recipe switches, gun damage, crate upgrades and so on.

## Heads up

- This is still a work in progress and hasn't been tested much in a real modpack yet, so expect some bugs.
- It uses the same mod id (`variedcommodities`) as the other community 1.20.1 port, so you can't install both at the same time.

## License

Same as the original: [Creative Commons Attribution-NonCommercial 3.0](https://creativecommons.org/licenses/by-nc/3.0/) (see [LICENSE](LICENSE)). You're free to share and change it, as long as you credit Noppes and don't use it commercially.

This port isn't affiliated with or endorsed by Noppes.
