# Botanic Thaumaturge 0.18.0 for Minecraft 26.1.2

Experimental NeoForge port, Java 25. This build has not been tested inside Minecraft.
The 0.18.0 port builds on the 0.17.2 branch and includes reconstructed sources.

## Local build on Windows
Use Prism Launcher with Minecraft 26.1.2 and NeoForge 26.1.2.130 already installed and launched. The scripts use the Prism java-runtime-epsilon JDK 25 and the library cache under %APPDATA%/PrismLauncher. Python 3.11 or newer is required.
Place the following six NeoForge JARs in libs/ (not redistributed):
- Botania Revived 3.0.6
- Thaumaturge 1.1.0
- Curios 15.0.1
- GeckoLib 5.5.3 for 26.1.2
- Jade 26.1.12
- JEI 29.54.0.123

From a clean source directory run these commands in PowerShell.

```powershell
$jdk = "$env:APPDATA/PrismLauncher/java/java-runtime-epsilon/bin"
& "$jdk/javac.exe" CompilePort.java CompileTests.java CheckClasses.java
python package.py
python check.py
```

For gameplay also install the dependencies of those mods, including Patchouli 26.1-94, Lithostitched 1.8.1 and Mezz Config 0.7.4 for JEI.
Test in a new world. Do not mix the 1.21.1 and 26.1.2 editions in one instance.

The JAR is written to the project root. Use a fresh checkout for a clean build.
