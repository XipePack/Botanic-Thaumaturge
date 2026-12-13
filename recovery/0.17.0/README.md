# 0.17.0 source recovery

The 0.16.2 Gradle project does not build the 0.17.0 binary. This directory is outside the build. RelayTarget and SimpleArt were recovered from earlier edits. Their saved class files matched the distributed JAR byte for byte. Existing files in the old source tree also need review.

To recover packaged resources into a new directory with Java 21, run from this directory:

```
java ExtractResources.java BotanicThaumaturge-0.17.0.jar recovered-resources
```

The tool checks the original SHA-256 before extracting. Review META-INF separately because Gradle adds credits and license files. Do not mix the recovered resources with the old Java code in a release.

## Remaining source filenames identified from class metadata

- ArcaneRenderer.java
- Architecture.java
- CreativeGroup.java
- CreativeSectionsMixin.java
- CreativeSidebar.java
- CrystalRenderer.java
- DeviceClient.java
- Familiar.java
- FocusRenderer.java
- GlassDoors.java
- JadeMagic.java
- JeiMagic.java
- Menace.java
- MysticalFlowersMixin.java
- MysticalPages.java
- PrismFocus.java
- PrismScreen.java
- Ranges.java
- RelayAim.java
- ResearchArtMixin.java
- ResonanceRenderer.java
- ResonanceRules.java
- Resonator.java
- SpiritBlade.java
- SpiritClient.java
- SpiritDesign.java
- SpiritRules.java
- Spirits.java
- VisLock.java
- VisWings.java
