# Handy

A Minecraft plugin that summons a floating, animated 3D hand companion built entirely from BlockDisplay entities. The hand follows its owner, defends against attackers, grabs and lifts entities with telekinesis, and strikes lightning on command.

Built for **Paper/Spigot 1.21** with **Java 21**.

---

## Features

### Companion AI
- Follows its owner with smooth, natural wandering behavior
- Hovers at the owner's side and occasionally looks toward them
- Automatically teleports if too far away
- Persists across world changes and reconnections

### Combat System
- **Defense** - When the owner is attacked, the hand intercepts and pushes the threat away
- **Attack** - Punches the attacker with a 3-hit combo system, knockback, and damage
- **Lightning** - Left-click to strike lightning where you're looking, with a dramatic overhead animation

### Telekinetic Grab
- **Right-click** an entity to grab it with a fingertip pinch animation
- The hand flies to the target, closes its fingers, and lifts them into the air
- Once grabbed, the entity follows wherever you look (telekinesis at 6 blocks distance)
- **Left-click** to release, or **right-click** the entity again as a backup
- Pulsing finger squeeze animation while holding

### 3D Voxel Hand Model
- ~130 BlockDisplay entities forming a detailed hand with:
  - Wrist, palm, knuckles
  - 5 individually animated fingers (thumb, index, middle, ring, pinky)
  - Each finger has 3 segments (base, mid, tip) with independent curl
- Blue metallic color scheme (Blue Concrete, Cyan Terracotta, Light Blue accents)
- Smooth rotation and movement using `setTeleportDuration` interpolation

### Animations
| State | Description |
|-------|-------------|
| `IDLE` | Gentle floating bob and sway |
| `FOLLOWING` | Smooth pursuit toward owner |
| `DEFENDING` | Intercepts between owner and attacker |
| `ATTACKING` | Punching lunge with fist curl |
| `GRABBING` | Fingers close into a precision pinch grip |
| `LIFTING` | Pulsing finger squeeze with roll/pitch oscillation |
| `PUSHING` | Open-palm shove |
| `SHOOTING_LIGHTNING` | Fingers spread above head, lightning cast |

---

## Commands

| Command | Description |
|---------|-------------|
| `/handy` | Toggle Handy on/off |
| `/handy spawn` | Spawn Handy |
| `/handy despawn` | Remove Handy |
| `/handy release` | Release grabbed entity |
| `/handy status` | Show current state info |

**Permission:** `handy.use` (default: true)

---

## Controls

| Input | Action |
|-------|--------|
| Right-click on entity | Grab / Release entity |
| Left-click (while grabbing) | Release entity |
| Left-click (while not grabbing) | Strike lightning |
| Look around (while grabbing) | Telekinesis - move entity |

---

## Building

```bash
./gradlew build
```

The compiled JAR will be in `build/libs/`.

### Development Server

```bash
./gradlew runServer
```

Uses [run-paper](https://github.com/jpenilla/run-task) plugin to automatically set up a Paper 1.21 test server.

---

## Installation

1. Build the plugin or download the JAR from [Releases](../../releases)
2. Place the JAR in your server's `plugins/` folder
3. Restart or reload the server
4. The hand spawns automatically when the owner joins

---

## Project Structure

```
src/main/java/dev/laxmanwe/handy/
├── Handy.java              # Main plugin class, lifecycle management
├── animation/
│   └── AnimationState.java # Animation state enum
├── behavior/
│   └── HandBehavior.java   # AI controller (follow, defend, attack, grab, lightning)
├── command/
│   └── HandyCommand.java   # /handy command handler
├── entity/
│   └── HandEntity.java     # 3D hand rendering, animations, BlockDisplay management
├── listener/
│   └── HandyListener.java  # Event listeners (damage, interact, join/quit)
├── model/
│   ├── HandBlock.java      # Single voxel block data
│   ├── HandModel.java      # Full hand geometry (wrist, palm, fingers)
│   └── HandPart.java       # Hand part enum (18 segments)
└── util/
    └── MathUtil.java        # Rotation, interpolation, smoothstep utilities
```

---

## Technical Details

- Each finger segment curls independently using **Rodrigues' rotation formula** around its pivot point
- Model coordinate system: X (pinky to thumb), Y (palm to back), Z (wrist to fingertips)
- Block scale: `0.22` blocks per voxel unit
- Tick rate: every tick (50ms / 20 TPS)
- Animation oscillation values are tuned above Minecraft's network position threshold (~1/32 block) for client visibility

---

## Requirements

- **Minecraft Server:** Paper or Spigot 1.21+
- **Java:** 21+

---

## License

This project is open source. Feel free to use, modify, and distribute.
