MY MODS WORKSPACE (Minecraft 26.3, Fabric)

  natorlib             Nator's Dependency Library 1.0.0 (shared helpers)
  block-tracker-table  Block Tracker Table 3.0.0 (needs natorlib)
  (Block Tracker Table replaces the old Debris Split mod)

BUILDING (GitHub, as before)
1. Use a NEW repository (or delete everything in the old one first) and upload
   the CONTENTS of this folder.
2. If the hidden .github folder did not upload: Add file > Create new file, name
   it .github/workflows/build.yml and paste in build.yml from this zip.
3. Actions tab > open the green run > download "mod-jars" at the bottom.
4. Unzip. Use natorlib-1.0.0.jar and block-tracker-table-3.0.0.jar (not -sources).
5. Put both in .minecraft/mods with Fabric API. DELETE the old debris-split jar.

USING BLOCK TRACKER TABLE
A small rounded grey counter sits in the top-left of your screen. It shows the block
being tracked and the total, then each player's name, percentage and share, with a thin
bar along the bottom showing the percentage split. Little bars at the right bounce while
it is counting and go flat when it is frozen or stopped. The settings screen (J) keeps the
table look.

KEYBINDS (Options > Controls > Key Binds > "Block Tracker Table"; all changeable)
  J  open settings screen
  K  start        begin counting from now (or carry on after Stop)
  U  stop         stop counting; blocks mined while stopped are skipped
  I  freeze       freeze / unfreeze the display (counting carries on underneath)
  N  show table
  M  hide table
  Z  reset        press twice within 3 seconds to confirm

COMMANDS (client side, no op): /btt start | stop | freeze | show | hide | reset | status | gui

SETTINGS SCREEN
  Header: type the two usernames (X and Y).
  Arrows: left side changes player one, right side changes player two.
          Single arrow = 1%, double arrow = 10%. The two always add up to 100
          (starts at 100 / 0). Raising one lowers the other.
  Block:  type any block, e.g. ancient_debris or minecraft:diamond_ore.
          Changing the block resets the table.
  Save / Cancel.

ROUNDING: whole blocks only. The player with the LOWER percentage is rounded
down, the other player gets the remainder, so the two always add up exactly.
(50/50 on an odd number: player two gets the lower half.)

SETTINGS FILE: .minecraft/config/block-tracker-table.properties (the old
debris-split settings are not used; press Start again).

LIBRARY (com.natorlib)
  config.ModConfig, hud.HudPanel, stats.BlockStats, command.LibCommands

MAKING A NEW MOD
Copy the block-tracker-table folder, rename it, edit its build.gradle and
fabric.mod.json, add  include 'its-folder-name'  to settings.gradle, and keep
the natorlib dependency lines.
