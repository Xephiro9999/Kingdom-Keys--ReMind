## __12.26.1__
*(Month.Year.Iteration)*

---

---
### ___General Changes/Fixes___
- **[QoL]** Silence now has an audio cue when trying to cast Magic to let afflicted players know they are Silenced.
- **[Form Loadout]** Limit Form now has Strike Raid included.
- **[FIX]** ??????????? would crash saying it requires EFM.
- **[FIX]** Silence is fixed and works.
- **[FIX]** Turned off Debug from the Situation Gauge to prevent console spam.
- **[FIX]** Comet/Meteor no longer damage or affect the caster.
- **[FIX?]** Ars Arcanum RC not showing consistently on Servers.
- **[FIX?]** Aerial Slam RC not showing consistently on Servers.
- **[FIX]** Walker Abilities should work better and more consistently.
- **[FIX]** Komory Bat no longer has ESP/Wall Hacks.
- **[FIX]** Confuse/Confusera/Confusega no longer affect party members.
- **[FIX]** Crash when trying to get into someone's POV while in Spectator.
- **[FIX]** Dark Step no longer stops all momentum.
- **[REWORK / QoL]** NG+ Rewards are now **DATA DRIVEN**! Meaning you can make a datapack to customize NG+'s ability paths! 
  - The files are split as `common.json`, `warrior.json`, `mystic.json`, and `guardian.json`. All can be found in `..\data\kkremind\ng_plus\`
- **[REWORK]** Steal now can take items from the mob's loot pool alongside munny!
- **[CHANGE]** Spellblade has a better visual now.
- **[ADDED]** Tonberry Spawn Egg
- **[ADDED]** Cactuar Spawn Egg

---

---
### New Consumables
*Able to be equipped like Potions, Hi-Potions, Etc.*

- Chocobo Feather
  - Grants Haste to the user for 30 Seconds.
- Chocobo Wing
  - Grants Haste to the user and nearby party members for 30 seconds.
- Light Curtain
  - Grants Protect to the user for 30 seconds.
- Lunar Curtain
  - Grants Shell to the user for 30 seconds.
- Healing Spring
  - Grants Regen to the user for 30 seconds.

---

---
### New Spells
- Protect/Protectra/Protectga
  - Cost: 50 MP
  - Grants Protect Status Effect for (10/20/30 + 10% MAG) Seconds.
- Shell/Shellra/Shellga
  - Cost: 50 MP
  - Grants Shell Status Effect for (10/20/30 + 10% MAG) Seconds.
---

---

### New Status Effects

- Protect
  - Grants the user flat KK DEF, scaling with tier. (15/30/45)
- Shell
  - Reduces incoming damage from Magic by a % scaling with tier. (10%/15%/20%)
  - Reduces incoming healing from any source by a % scaling with tier. (20%/25%/30%)
---

---
### New Melding Recipes

### Regen

- Curaga + Poison
### Regenra

- Regen + Regen

### Regenga

- Regenra + Regenra
- Regen + Regenra

---

---


### Ability Adjustments

**[REWORK / NERF] MP Shield**

MP Shield was providing far more survivability than originally intended, especially when paired with multiple instances of MP Rage.

- Damage absorption reduced from 100% to 50%.
- MP consumption increased from 1.5 to 2 MP per point of damage absorbed.
- Fixed an issue where damage could be partially absorbed without consuming MP.
- Fixed an issue where the shield could absorb more damage than the user's remaining MP could afford.
- MP Shield remains inactive during MP Recharge.

**MP Shield + MP Rage Interaction**

MP Rage now has diminishing returns when used alongside an active MP Shield. Previously, stacking enough instances of MP Rage could effectively eliminate the MP cost of the shield.

- 1 MP Rage — 20% MP cost reduction.
- 2 MP Rages — 30% MP cost reduction.
- 3 MP Rages — 40% MP cost reduction.
- 4 MP Rages — 45% MP cost reduction.
- 5+ MP Rages — 50% MP cost reduction.

MP Rage's normal functionality remains unchanged outside of MP Shield.

***Why?*** MP Shield is intended to allow players to sacrifice their magical resources for additional survivability. It was never intended to provide practically free damage reduction. Players who invest in this combination will still be rewarded, but can no longer completely negate its intended resource cost.


---

---

## Keyblade Adjustments
*Why?* Simple: Too strong. Too over-tuned. Long time coming.

Affected Keyblades:
- Blitzer's Dream
  - Stats: 6/2 -> 13/8, 5 Abilities
- Crystal's Light
  - Stats: 4/4 -> 10/10, 5 Abilities
- Legend's Fang
  - Stats: 7/0 -> 13/5, 5 Abilities
- Wrongful Inheritor
  - Stats: 4/4 -> 10/10, 7 Abilities
- Pureblood
  - Stats: 5/3 -> 11/9, 5 Abilities
- Voidlight
  - Stats: 4/4 -> 9/9, 3 Abilities
- Gazing Omen
  - Stats: 0/5 -> 4/13, 5 Abilities
- Callous Cavaloir
  - Stats: 3/5 -> 8/12, 7 Abilities
- Sanguine Gaze
  - Stats: 6/2 -> 13/7, 8 Abilities
- Guardian's Hope
  - Stats: 2/6 -> 7/12, 8 Abilities
- 

---

---

#### *Saving the best for last...*
## Birth By Sleep's Finish Commands
I figured it was time to spice up the Finish RC. And what better way to do so than new Finish Commands?

This new menu/system is accessible by going to **[Items]** -> **[Finish Commands]**. 

The progression is basically the same as BBS. And so far only the Level 1 and 2 Finish Commands are functional. Experiment and see what fits you!

Finish RC when using normal Finish has been reworked depending on your SoA Choice.

__*Examples*__
#### Warrior = Ventus' Lv.1
#### Mystic = Aqua's Lv.1
#### Guardian = Terra's Lv.1

### **Added Finish Commands**
- Lv.1
  - Finish (Terra), default and usable only by Guardian only.
  - Finish (Aqua), default and usable only by Mystic only.
  - Finish (Ventus), default and usable only by Warrior only.


- Lv.2 - All Equipable regardless of Starting Choice.
  - Rising Rock 1 
  - Air Flair 1 
  - Magic Pulse 1 
  - Gold Rush
  - Heat Slash 1
- Lv. 3
  - [WIP]
