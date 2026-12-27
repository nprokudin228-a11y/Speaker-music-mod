# Speaker Music Mod

Minecraft Forge 1.20.1 (Java 17).

A single placeable speaker block. Right-click toggles playback. Playback is started on the logical server, so nearby players who have the mod installed hear it too.

## Custom sound
Place your OGG file at:

`src/main/resources/assets/speakermusic/sounds/speaker/music.ogg`

The sound event is `speakermusic:speaker_music`.

## Build
Run `gradlew build` (or `./gradlew build`) with Java 17. The mod jar is created in `build/libs/`.

## Controls
- Right-click the speaker: toggle sound on/off.
- Break the speaker: playback stops naturally when the sound finishes; the next version will add immediate stop synchronization.
