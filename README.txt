Coconut Backpack - Minecraft Forge 1.20.1

Install: put coconut_backpack-1.0.0.jar into your Minecraft instance's mods folder.
Requires Minecraft 1.20.1 and Minecraft Forge 47.x.

The Coconut Backpack appears in the Combat creative tab and equips in the chestplate slot.
While equipped, it automatically deploys when health is at or below 5% of maximum health.
It cancels incoming attacks for 5 seconds and plays a three-note note-block sequence.
It then has a 60-second cooldown. The cooldown is intentionally included to prevent repeated
activation while health remains critical.

Build the installable JAR from source:
1. Install a 64-bit Java 17 JDK and Gradle 8.5.
2. Open a terminal in this project folder.
3. Run: gradle build
4. The compiled mod will be at: build/libs/coconut_backpack-1.0.0.jar

The build requires internet access the first time so Gradle can download ForgeGradle
and the Minecraft Forge 1.20.1 dependencies. This environment could not reach those
repositories, so the compiled runtime JAR has not been produced or tested here.
