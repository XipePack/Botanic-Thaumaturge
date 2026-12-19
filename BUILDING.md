# Build 0.18.0

Use JDK 21. Place the following NeoForge 1.21.1 mod JARs in a local `libs/` folder. These dependencies are excluded from Git and from the output JAR.

- Botania Revived 3.0.3
- Thaumaturge 1.1.1
- Curios 9.6.1
- GeckoLib 4.9.6
- Jade 15.10.6
- JEI 19.76.1.482

Jade and JEI provide compile-time APIs for optional integrations. Keep unrelated mods out of this directory.

Run `./gradlew clean build` on Linux or macOS, or `.\gradlew.bat clean build` in Windows PowerShell. Gradle downloads the NeoForge toolchain on first use. Check `build/libs/` for the output. Test with a new world before using existing saves.
