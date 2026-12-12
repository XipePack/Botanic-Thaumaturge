# Building Botanic Thaumaturge 0.16.2

Install a JDK 21 and check that `java -version` and `javac -version` both report 21. Open a terminal in the folder containing build.gradle. The wrapper downloads Gradle 8.14.3. The first build also needs network access to the plugin and NeoForge repositories.

Create a directory named `libs` beside build.gradle. Download the Minecraft 1.21.1 NeoForge files below directly from their projects. Use these exact filenames.

| Project | File in libs/ |
| --- | --- |
| [Botania Revived](https://www.curseforge.com/minecraft/mc-mods/botania-revived/files) | Botania-Revived-1.21.1-3.0.3-NeoForge.jar |
| [Thaumaturge](https://www.curseforge.com/minecraft/mc-mods/thaumaturge/files) | thaumaturge-1.21.1-NeoForge-1.1.1.jar |
| [Curios API](https://www.curseforge.com/minecraft/mc-mods/curios/files) | curios-neoforge-9.6.1-1.21.1.jar |

### Windows PowerShell

```powershell
.\gradlew.bat clean build
```

### Linux or macOS

```sh
chmod +x gradlew
./gradlew clean build
```

The expected output is `build/libs/BotanicThaumaturge-0.16.2.jar`. The build runs ten Java test suites through the check task. Use `check` in place of `clean build` to run checks alone.

Before releasing, test the JAR in a fresh instance with all runtime dependencies. Check the two books, greenhouse detection, spreader binding and altar recipes in game. Keep local dependency JARs out of commits.
