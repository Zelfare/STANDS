# Stands (Star Platinum) - Fabric mod for Minecraft 26.4

A vanilla-feeling stand mod. Built automatically by GitHub, so you never touch Java or Gradle.

## Get the .jar (no coding)
1. Make a free repo on github.com (New repository).
2. Upload EVERYTHING in this folder, including the hidden `.github` folder, `gradlew`, and `gradle/`.
   (Easiest: install GitHub Desktop, "Add local repository", commit, publish.)
3. Open the repo's **Actions** tab. The `build` job runs (about 2-4 minutes).
4. When it's green, open the repo's **Releases** (right side) and download `stands-0.2.0.jar` from "Latest build".
   (Or click the finished run and download the `stands-jar` artifact, which is a zip containing the jar.)
5. In Lunar Client: pick a **26.4 Fabric** profile, open its gear icon > **Mods**, then drag the jar into the window.
   Lunar already bundles Fabric API, so you don't need to add it.

If the build is red, open the failed run, copy the red error lines and send them to Claude.

## Controls (all in Options > Controls > Stands, all rebindable to any key or mouse button)
| Action | Default | Notes |
|---|---|---|
| Summon / dismiss stand | R | |
| Time stop (5 seconds) | **unbound** | Set it yourself. Mouse 4 / Mouse 5 work. 20s cooldown. |
| Stand throw | double-tap Space | Optional extra key, unbound. 5s cooldown, ~50 blocks, no fall damage. |
| Stands settings | K | Change punch / throw / time stop sounds. |
| Punch | normal left click | Stand out + empty hand, sword or axe = ONE stand punch on mobs/players. Breaking blocks (trees etc.) is never affected. Other items stay vanilla. |

Craft a **Stand Arrow** (diamond over stick over feather), right click it to awaken your stand (costs 1 heart).

## Sounds
Open the settings screen (K): each sound has an id box, a Preset button, and a Play button.
Any sound id works, including custom ones from a resource pack (e.g. `mypack:ora`).
Settings are saved to `config/stands.json`.

## Tuning
All numbers are constants at the top of `src/main/java/dev/stands/StandManager.java`
(punch damage, throw distance/cooldown, time stop length, cooldown, radius).

## If the model looks off
The stand is an invisible armor stand wearing `assets/stands/models/item/star_platinum.json`.
Edit the `display.head` block at the bottom of that file: `translation` y moves it up/down, `scale` resizes,
`rotation` [0,180,0] flips it if it's facing backwards.
