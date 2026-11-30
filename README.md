# Aura Time (Fabric, Minecraft 26.3)
Client-side mod with a toggleable Kill Aura (default key: R).

## Build
1. Open https://fabricmc.net/develop, pick 26.3, and copy the exact loader / Loom / Fabric API versions into gradle.properties.
2. Install JDK 25.
3. Run `gradle wrapper` once, then `./gradlew build`.
4. Jar is in build/libs/ -> drop into your mods folder with Fabric API.

Tuning: edit RANGE and HIT_PLAYERS in AuraTimeClient.java.
Use it in singleplayer/your own worlds. Most multiplayer servers ban it.

## Build on GitHub (no installs)
Push this project to a GitHub repo. The workflow in .github/workflows/build.yml builds it automatically.
Open the repo's Actions tab -> latest run -> download "aura-time-jar" at the bottom.
