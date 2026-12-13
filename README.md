<img src="src/main/resources/botanic_thaumaturge.png" width="112" alt="Botanic Thaumaturge">

# Botanic Thaumaturge 0.17.0

A NeoForge 1.21.1 addon that connects Botania Revived and Thaumaturge. Grow hybrid flowers in glasshouses, encounter magical creatures, channel mana through arcane devices and infuse equipment at the Prismatic Altar.

[Release notes](docs/releases/0.17.0.md) · [Building](BUILDING.md) · [Credits](CREDITS.md)

## Source provenance

This tree was recovered from the distributed 0.17.0 JAR using Vineflower 1.11.1 and Java 21. Local names and comments were lost during compilation. The Java code includes manual corrections. The 1,402 packaged resources were checked byte for byte against the original. The published checksum applies only to the original JAR.

A clean build with Java 21 and Gradle 8.14.3 succeeded. The rebuilt JAR differs from the original in bytecode and manifest. It contains 132 classes instead of 133 because the separate compiler-generated ArcaneRenderer$1 switch map is absent. In-game behavior has not been verified.

Please report addon bugs here with mod versions and reproduction steps. Include the structure layout for altar or greenhouse issues. The Botania Revived and Thaumaturge teams do not maintain this addon.

Original addon code uses [GPLv3](LICENSE). See [license notes](LICENSE-NOTICE.md) for assets and third-party terms.

## Credits & Acknowledgements

Botanic Thaumaturge would not have been possible without the incredible work of the developers behind the following projects.

### 🌸 Botania

**Created by Vazkii and contributors.**

The original inspiration behind the botanical magic, mana systems, and magical flora featured in this addon.

[CurseForge](https://www.curseforge.com/minecraft/mc-mods/botania) • [GitHub](https://github.com/VazkiiMods/Botania) • [Official Website](https://botaniamod.net/)

### 🌿 Botania Revived

**Ported and maintained by VelronDevs.**

An unofficial NeoForge port of Botania that brings its magical experience to modern Minecraft versions.

[CurseForge](https://www.curseforge.com/minecraft/mc-mods/botania-revived) • [GitHub](https://github.com/Velron-Devs/Botania-Revived)

### 🔮 Thaumaturge

**Developed by Leclowndu93150, Iglee42, Saereth, Reclipse, DeadSix, Azanor13 and contributors.**

The foundation for the thaumaturgical mechanics, including vis, essentia, aspects, aura, and magical research.

[CurseForge](https://www.curseforge.com/minecraft/mc-mods/thaumaturge) • [GitHub](https://github.com/Leclowndu93150/Thaumaturge)

### 🔮 Thaumcraft

A special thanks to **Azanor (Azanor13)**, the original creator of [Thaumcraft](https://www.curseforge.com/minecraft/mc-mods/thaumcraft), for creating one of Minecraft's most iconic magic mods and inspiring generations of magical adventures. Without his incredible work, this addon would not have been possible.
