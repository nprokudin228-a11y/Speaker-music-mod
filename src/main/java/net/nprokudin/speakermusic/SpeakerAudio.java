package net.nprokudin.speakermusic;

import java.io.ByteArrayInputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SpeakerMusicMod.MOD_ID, value = Dist.CLIENT)
public final class SpeakerAudio {
    private static final Map<BlockPos, Clip> CLIPS = new ConcurrentHashMap<>();
    private static final double HEAR_DISTANCE = 24.0;
    private SpeakerAudio() {}

    public static void play(BlockPos pos, byte[] data) {
        stop(pos);
        try (AudioInputStream stream = AudioSystem.getAudioInputStream(new ByteArrayInputStream(data))) {
            Clip clip = AudioSystem.getClip();
            clip.open(stream);
            CLIPS.put(pos.immutable(), clip);
            updateVolume(pos, clip);
            clip.loop(Clip.LOOP_CONTINUOUSLY);
            clip.start();
        } catch (Exception ex) {
            System.err.println("[Speaker Music] Could not play WAV: " + ex.getMessage());
        }
    }

    public static void stop(BlockPos pos) {
        Clip clip = CLIPS.remove(pos);
        if (clip != null) {
            clip.stop();
            clip.close();
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            CLIPS.keySet().forEach(SpeakerAudio::stop);
            return;
        }
        for (Map.Entry<BlockPos, Clip> entry : CLIPS.entrySet()) {
            updateVolume(entry.getKey(), entry.getValue());
        }
    }

    private static void updateVolume(BlockPos pos, Clip clip) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        double distance = mc.player.distanceToSqr(pos.getX()+0.5, pos.getY()+0.5, pos.getZ()+0.5);
        if (distance > HEAR_DISTANCE * HEAR_DISTANCE) {
            setGain(clip, -80.0F);
        } else {
            double ratio = Math.max(0.02, 1.0 - Math.sqrt(distance) / HEAR_DISTANCE);
            setGain(clip, (float)(20.0 * Math.log10(ratio)));
        }
    }

    private static void setGain(Clip clip, float db) {
        if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
        }
    }
}
