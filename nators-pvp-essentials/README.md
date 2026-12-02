# Nator's Pvp Essentials (mod id: `maceswap`)

Client-side Fabric mod for Minecraft Java 26.3. Hit a player or mob while holding a sword or axe and your
selected hotbar slot instantly switches to the first mace in your hotbar. Needs **natorlib 1.0.0+**
(Nator's Dependency Library) and Fabric API. Nothing is needed on the server.

## Install
Put these three in `mods/`: `nators-pvp-essentials-1.0.0.jar`, `natorlib-1.0.0.jar`, Fabric API 0.161.0+26.3.

## What it does
- Triggers on the attack (Fabric `AttackEntityCallback`, client side), so there is no delay.
- Only looks at hotbar slots 0-8. Several maces: first one, left to right. No mace: nothing happens.
- The slot is changed with `Inventory#setSelectedSlot`, like scrolling. The vanilla client sends its normal
  slot packet. No custom packets.
- Does nothing while a screen is open, while dead or spectating, or while using an item (eating, bow, shield).
- Optional swap back: after N ticks (0 = off, max 40) it returns to the slot you were on. Each further hit
  while on the mace restarts the countdown. If you pick another slot yourself, swap back is cancelled.

## Modules and the menu
Press **G** (rebind it in Controls) or type `/maceswap gui` to open the module menu. Click a module to switch it ON/OFF.
Everything extra is **off by default**. Items must be in your **hotbar** (slots 1-9).

- **Mace Swap** (on by default): see above. The slot change is now also sent to the server immediately, before the
  hit, so the hit that triggers the swap lands with the mace instead of the sword.
- **Auto Cart (bow shot)**: release a drawn bow while aiming at the TOP of a block. It places a rail there, places a
  TNT minecart on it, then returns to your bow. Needs a rail (or powered rail) and a TNT minecart in the hotbar.
- **Auto Cart (flint & steel)**: right-click a block with flint and steel. It places a rail one block in front of the
  fire in the direction you face (needs solid ground there), places a TNT minecart, then shoots a LOADED crossbow,
  then returns to your slot. Needs a rail, a TNT minecart and a crossbow in the hotbar.
- **Shield Break + Stun Slam**: when your crosshair is already on a player who is blocking, inside normal reach, it
  swaps to an axe and hits, then 2 ticks later swaps to a mace and hits, then returns. It never aims for you and never
  extends reach. Waits for a charged swing. 1 second cooldown between sequences.

Extra commands: `/maceswap cartbow | cartflint | stunslam | gui`.
Each step runs every 2 ticks (one action per step) so the server keeps up.

**Warning:** auto-placing, auto-attacking and slot swapping are the kind of thing many PvP servers ban. Only use
these on servers that allow them.

## Config: `config/maceswap.properties`
This is a **properties file, not JSON**, because natorlib's ModConfig is properties based.
Missing keys use the defaults below. Changes made by command are saved immediately.

| key | default | meaning |
|---|---|---|
| `enabled` | true | master switch |
| `swords` | true | sword in hand triggers swap |
| `axes` | true | axe in hand triggers swap |
| `swapBackDelay` | 0 | ticks before returning (0 = off, 0-40) |
| `onlyPlayers` | false | only swap when hitting players |
| `onlyShielding` | false | only swap when the target is blocking with a shield |
| `ignorePetsVillagers` | true | skip tamed TamableAnimals (wolves, cats, parrots), villagers, wandering traders |

There is no in-game settings screen (no Mod Menu / Cloth Config integration). Use the commands below.

## Keybinds (Options > Controls > "Nator's Pvp Essentials")
- Toggle Mace Swap (unbound by default)
- Swap to Mace (unbound by default). Same safety checks, never swaps back automatically.

## Commands
`/maceswap` shows status. `/maceswap <toggle | swords | axes | onlyplayers | onlyshield | ignorepets | delay_up | delay_down>`
flips a setting. `delay_up` / `delay_down` change the delay in steps of 5 ticks; edit the file for exact values.

## Build (inside the my-mods workspace)
- The folder `nators-pvp-essentials/` sits next to `natorlib/` and `block-tracker-table/`, and the root
  `settings.gradle` has `include 'nators-pvp-essentials'`. Its `build.gradle` has no Loom version because the root
  `build.gradle` supplies it, and it uses the `:natorlib` project.
- Upload the whole workspace to GitHub and let the Actions workflow run `gradle build` (same as your other mods).
- Output: `nators-pvp-essentials/build/libs/nators-pvp-essentials-1.0.0.jar` (not the `-sources` jar).

## Differences from 1.21.11 APIs
- Unobfuscated Mojang names, no mappings; Fabric dependencies use `implementation`, not `modImplementation`.
- `ResourceLocation` is now `Identifier`.
- Key bindings are `KeyMapping` registered with `KeyMappingHelper`, and need a `KeyMapping.Category`.
- `Inventory#selected` is private; use `getSelectedSlot()` / `setSelectedSlot(int)`.
- Java 25.

## Fixes made for 26.3 (not compiled here, please paste any build error)
1. `InputConstants.Type.KEYSYM` is now `InputConstants.Type.KEYBOARD`.
2. The GLFW import was removed (26.3 uses SDL). The unbound default is `InputConstants.UNKNOWN.getValue()`.
   If that line fails, use a real key such as `InputConstants.KEY_G` instead.
3. `Minecraft.screen` was removed in 26.2: use `mc.gui.screen()`.
4. `EntityType.ARMOR_STAND`, `VILLAGER` and `WANDERING_TRADER` no longer exist under those names, so entities are
   now matched by registry id (`minecraft:armor_stand`, `minecraft:villager`, `minecraft:wandering_trader`).

Confirmed against Fabric's docs: `AttackEntityCallback.interact(Player, Level, InteractionHand, Entity, @Nullable
EntityHitResult)` returns `InteractionResult`, and it fires before the spectator check (the code checks that itself).

Still from memory, most likely to need a one-line fix:
- `Inventory#getSelectedSlot()` / `setSelectedSlot(int)`, `Inventory#getItem(int)`
- `LivingEntity#isBlocking()`, `TamableAnimal#isTame()`, `ItemTags.SWORDS` / `ItemTags.AXES`
- Whether the hit that triggers the swap is made with the mace (expected yes, only testable in game).
- Tamed horses and other non-TamableAnimal pets are not covered by "ignore pets".

Some servers ban auto-swap mods. Check the rules before using it.

## Test checklist
1. Sword in slot 1, mace in slot 4. Hit a zombie. Slot jumps to 4 immediately.
2. Same with an axe. Then turn `axes` off: no swap.
3. No mace in the hotbar (mace only in the main inventory): no swap, nothing moves.
4. Two maces (slots 3 and 6): goes to slot 3.
5. `swapBackDelay=10`: hit, mace for about 0.5 s, then back to the sword slot. Hit again while on the mace: timer restarts. Scroll away in between: no jump back.
6. Toggle key (after binding): chat shows ON/OFF; when OFF, hitting does nothing.
7. Open inventory or chat, then hit: no swap. Eating or drawing a bow while attacking: no swap. Spectator or dead: no swap.
8. `onlyPlayers=true`: zombie does nothing, another player swaps. `onlyShielding=true`: only swaps against a blocking player.
9. Tamed wolf and villager: no swap with `ignorePetsVillagers=true`; swap when false.
10. Manual key: goes to the first mace, does not swap back.
11. Check the server shows no kick or "invalid packet" message after rapid swaps.

## New in this version: still unverified (could not compile here)
From a working 26.3 mod's source: `Minecraft.hitResult`, `MultiPlayerGameMode.useItemOn(player, hand, BlockHitResult)`,
`useItem(player, hand)`, `releaseUsingItem(player)`. From memory, most likely to need a one-line fix:
`ServerboundSetCarriedItemPacket(int)`, `MultiPlayerGameMode.attack(Player, Entity)`, `Player#getAttackStrengthScale`,
`LivingEntity#getTicksUsingItem()` / `getUseItem()`, `BlockState#isAir()`, `Entity#getDirection()`,
`UseBlockCallback` lambda `(player, level, hand, hitResult)`, `InputConstants.KEY_G`, `Button#setMessage`.
Game-rule unknowns that only a test can settle: whether the stun slam axe hit disables the shield right after the
swap (a slot change can reset the swing charge), and whether a bow-triggered cart lands where you expect.
