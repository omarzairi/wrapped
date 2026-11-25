# ChatGPT prompt pack 01: the Sobek region

How to use it:
1. Open a new ChatGPT chat. Attach the approved hero image (`Downloads\Chibi Pharaoh Mummy Warrior.png`) and paste the **style rules** message first.
2. Then paste one prompt at a time, in priority order. One image per prompt.
3. Download each result as PNG into `D:\3_ENICAR\Projects\DesignPatterns\art-inbox\` with the file name given. The builder slices, scales and rigs them.
4. If an image comes back with a checkerboard, white or grey background instead of real transparency, reply: *"Same image, but with a truly transparent background (alpha), no checkerboard."*
5. If parts touch or overlap, reply: *"Same parts, but spread further apart so no two parts touch."*

The characters and props are drawn **facing right, in side view**. Gameplay lighting is added by the game, so the art should have soft, even light and no ground shadows.

---

## Style rules (paste once, first)

```
For this whole chat you are making game art for my 2D side-view action game "WRAPPED" (an Egyptian underworld adventure).
Match the attached image's art style exactly in every image: the same thick dark ink outlines, soft hand-painted shading, level of detail, cute-but-fierce chibi proportions, and a dark palette of near-black, deep teal and warm gold.
Rules for every image unless I say otherwise:
- side view, facing right
- soft even lighting, no cast shadow on the ground
- no text, no labels, no numbers, no grid lines, no frames
- for "parts sheets": draw every part as a separate, complete piece (joint ends fully drawn and rounded so they can rotate), all at the same scale, laid out with lots of empty space between pieces so no two pieces touch or overlap, on a fully transparent background (real alpha, not a checkerboard)
Reply "ready" and wait for my first request.
```

---

## Priority 1: enemies (the ones in the game now, drawn for real)

### 1. Tomb Scarab, the small flyer → `scarab_parts.png` (square)
```
Parts sheet. Subject: "Tomb Scarab", a small flying sacred-scarab beetle enemy. Glossy dark teal shell with a gold rim and an engraved gold sun disc, small glowing teal eye, thin black legs, translucent shimmering wings.
Parts: 1) body (shell, head and legs together, wings removed) 2) front wing, fully spread 3) back wing, fully spread.
Square image.
```

### 2. Sobek Hatchling, the hopping baby crocodile → `hatchling_parts.png` (square)
```
Parts sheet. Subject: "Sobek Hatchling", a baby crocodile enemy that runs and hops. Dark green-teal scales, cream belly, oversized head with small sharp teeth, angry glowing teal eye, a tiny gold collar with a teal gem.
Parts: 1) head with upper jaw, mouth closed 2) lower jaw 3) body 4) tail base 5) tail tip 6) front leg 7) back leg.
Square image.
```

### 3. Reed Lurker, the new water ambusher → `lurker_parts.png` (square)
```
Parts sheet. Subject: "Reed Lurker", an enemy that hides under dark water and rises to spit water bolts. An eel-like serpent with a crocodile snout, dark teal skin with gold stripes, a bony fin crest along its back, one glowing teal eye.
Parts: 1) head with upper jaw, mouth open 2) lower jaw 3) neck segment 4) body segment 5) fin crest.
Square image.
```

## Priority 2: the mini-boss

### 4. The Drowned Priest → `priest_parts.png` (portrait)
```
Parts sheet. Subject: "The Drowned Priest", a mini-boss about twice as tall as the hero: a gaunt mummified high priest of Sobek wearing a crocodile-skull mask with glowing teal eyes, wet tattered linen robes in deep teal and bone white, gold collar and bracelets, water dripping from him. He carries a long bronze staff topped with a crocodile head and a glowing teal gem.
Parts: 1) head with mask 2) torso with collar 3) robe skirt 4) back upper arm 5) front upper arm 6) back forearm with hand 7) front forearm with hand in an open grip 8) the staff on its own, vertical 9) back leg 10) front leg.
Portrait image.
```

## Priority 3: the world (terrain, backgrounds, props)

### 5. Stone wall texture → `stone_tile.png` (square)
```
NOT a parts sheet. A seamless tileable texture, square, flat front-on view with no perspective and even lighting: dark ancient Egyptian temple stone blocks, worn, faint carved hieroglyphs and teal mineral stains, in the same painted style. It must tile seamlessly on all four sides. No objects, no transparency needed.
```

### 6. Ledge top trim → `ledge_trim.png` (landscape)
```
A long horizontal edge trim for the top of stone ledges in a 2D platformer, seen from the side: the carved top lip of a stone block with a thin gold inlay line, a little moss and a few water drips hanging below. One continuous strip across the full width, seamless from left to right, with a transparent background above and below it.
Landscape image.
```

### 7. Background: the flooded temple hall → `bg_flooded_hall.png` (landscape)
```
NOT a parts sheet. A far-background painting for a side-scrolling level: the inside of a flooded underground temple of Sobek. Huge carved columns with crocodile reliefs, hieroglyph walls, hanging tattered banners, faint shafts of teal light from above, still dark water reflecting gold torchlight, mist.
It is the farthest layer: no characters, no floor or platforms in the foreground, the bottom third darker and simpler, low contrast and soft depth so the gameplay stays readable on top.
Landscape image.
```

### 8. Background: the well shaft → `bg_well_shaft.png` (portrait)
```
NOT a parts sheet. A far-background painting for a tall vertical room: looking at the inside wall of a deep, round, ancient well shaft in a flooded Egyptian temple. Spiral carved ledges fading into darkness below, roots and chains hanging down, a dim teal glow from the water far below and a thin gold light from far above.
It is the farthest layer: no characters, no foreground platforms, low contrast and soft depth.
Portrait image.
```

### 9. Props → `props_sobek.png` (square)
```
Parts sheet of separate props (each object complete and isolated): 1) wall torch sconce with a gold flame 2) standing bronze brazier 3) broken carved column 4) small statue of Sobek, the crocodile-headed god 5) hanging chain 6) cluster of papyrus reeds 7) lotus flowers floating on a lily pad 8) tattered hanging banner with a crocodile emblem 9) clay urn 10) small pile of rubble.
Square image.
```

### 10. Rest shrine, doors, secret wall → `shrine_doors.png` (square)
```
Parts sheet of separate objects: 1) "Shrine of Osiris", the rest point: a small stone altar with a glowing golden ankh on top, two lit candles and offerings 2) a heavy stone gate slab, tall and narrow, carved with a crocodile, that slides down to lock a room 3) a cracked section of stone wall with light leaking through the cracks (a breakable secret wall).
Square image.
```

## Priority 4: upgrades for characters that already exist

### 11. Sobek, full parts sheet → `sobek_parts.png` (portrait)
Attach the Sobek concept image (`Downloads\Egyptian Hollow Knight–Style Asset Sheet.png`) along with this prompt.
```
Parts sheet. Subject: Sobek, the crocodile god boss, exactly as designed in the second attached image (same armor, gold, colors and proportions), side view facing right, standing.
Parts: 1) head with upper jaw, mouth closed 2) lower jaw 3) torso with chest armor 4) kilt 5) back upper arm 6) front upper arm 7) back forearm with hand 8) front forearm with hand 9) back thigh 10) front thigh 11) back shin with foot 12) front shin with foot 13) tail base 14) tail tip.
Portrait image.
```

### 12. The mummy prince, full parts sheet → `hero_parts.png` (portrait)
```
Parts sheet. Subject: the exact same mummy prince as in the first attached image (same headdress, bandages, colors, glowing eyes, proportions), side view facing right.
Parts: 1) head with the striped headdress 2) torso 3) belt and kilt 4) upper arm 5) forearm with hand 6) the curved khopesh sword on its own 7) thigh 8) shin with foot 9) a long loose bandage strip, straight and horizontal.
Portrait image.
```

### 13. Small icons → `icons.png` (square)
```
Parts sheet of small game icons, each isolated: 1) "Ankh Shard", a broken glowing golden ankh fragment (raises max health) 2) the Scale of Sobek relic: a teal crocodile scale set in gold and wrapped in linen 3) a Ka charge: a tiny teal-and-gold scarab gem 4) a gold sun disc with rays.
Square image.
```
