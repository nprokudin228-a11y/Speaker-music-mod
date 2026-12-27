# Speaker Music Mod

Minecraft Forge 1.20.1 / Java 17.

Adds one speaker block. Right-click it to open the music menu.

## Current prototype
- Select a local **WAV** file from the computer.
- The client sends the file to the server.
- The server relays it to players within 32 blocks in the same dimension.
- Each client plays it in a loop and fades it with distance (audible range: 24 blocks).
- Stop button stops playback for nearby players.

All players who should hear the uploaded music need this mod installed on the client and the server.

## Current limits
- WAV only (PCM WAV supported by the Java audio system).
- Maximum upload size: 1 MiB.
- This is an early prototype; MP3/OGG, a playlist, and a more polished in-game audio mixer are not implemented yet.
- Playback uses the computer's Java audio output rather than Minecraft's sound mixer, so Minecraft's master/music sliders may not control it.

## Build
Use Java 17 and run `gradle build`. GitHub Actions is configured to build the jar on pushes.
