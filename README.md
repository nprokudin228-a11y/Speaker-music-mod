# Speaker Music Mod

Minecraft Forge 1.20.1 (Java 17).

Adds one placeable speaker block. Right-clicking it plays the custom sound from the speaker's position. The sound is sent by the server, so nearby players who have the mod installed can hear it in multiplayer.

## Add your sound
The audio file is not included yet. Add an OGG file at:

`src/main/resources/assets/speakermusic/sounds/speaker/music.ogg`

The registered sound event is `speakermusic:speaker_music`.

## Build
GitHub Actions is configured to build the mod on pushes. The mod jar should appear as a workflow artifact after a successful build.

## Controls
- Right-click the speaker: play the sound.
- Right-click again: play it again (this first version does not yet have a looping on/off mode).
- Break the speaker: removes the block.
