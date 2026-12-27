package net.nprokudin.speakermusic;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class NetworkHandler {
    public static final int MAX_FILE_BYTES = 1024 * 1024;
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SpeakerMusicMod.MOD_ID, "network"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static boolean registered = false;
    private NetworkHandler() {}

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.messageBuilder(UploadPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UploadPacket::encode).decoder(UploadPacket::decode)
                .consumerMainThread(UploadPacket::handle).add();
        CHANNEL.messageBuilder(StopPacket.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(StopPacket::encode).decoder(StopPacket::decode)
                .consumerMainThread(StopPacket::handle).add();
        CHANNEL.messageBuilder(MusicPacket.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MusicPacket::encode).decoder(MusicPacket::decode)
                .consumerMainThread(MusicPacket::handle).add();
        CHANNEL.messageBuilder(StopMusicPacket.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(StopMusicPacket::encode).decoder(StopMusicPacket::decode)
                .consumerMainThread(StopMusicPacket::handle).add();
    }

    private static boolean validSpeaker(ServerPlayer player, BlockPos pos) {
        return player.level() instanceof ServerLevel
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0
                && player.level().getBlockState(pos).is(SpeakerMusicMod.SPEAKER.get());
    }

    public static class UploadPacket {
        private final BlockPos pos;
        private final String fileName;
        private final byte[] data;

        public UploadPacket(BlockPos pos, String fileName, byte[] data) {
            this.pos = pos; this.fileName = fileName; this.data = data;
        }
        static void encode(UploadPacket p, FriendlyByteBuf b) {
            b.writeBlockPos(p.pos); b.writeUtf(p.fileName, 64); b.writeByteArray(p.data);
        }
        static UploadPacket decode(FriendlyByteBuf b) {
            return new UploadPacket(b.readBlockPos(), b.readUtf(64), b.readByteArray(MAX_FILE_BYTES));
        }
        static void handle(UploadPacket p, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null && p.data.length > 44 && p.data.length <= MAX_FILE_BYTES
                    && p.fileName.toLowerCase(java.util.Locale.ROOT).endsWith(".wav")
                    && isWave(p.data) && validSpeaker(sender, p.pos)) {
                ServerLevel level = (ServerLevel) sender.level();
                MusicPacket packet = new MusicPacket(p.pos, p.fileName, p.data);
                CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        p.pos.getX() + 0.5, p.pos.getY() + 0.5, p.pos.getZ() + 0.5,
                        32.0, level.dimension())), packet);
            }
            ctx.get().setPacketHandled(true);
        }
        private static boolean isWave(byte[] d) {
            return d.length > 12 && d[0]=='R' && d[1]=='I' && d[2]=='F' && d[3]=='F'
                    && d[8]=='W' && d[9]=='A' && d[10]=='V' && d[11]=='E';
        }
    }

    public static class StopPacket {
        private final BlockPos pos;
        public StopPacket(BlockPos pos) { this.pos = pos; }
        static void encode(StopPacket p, FriendlyByteBuf b) { b.writeBlockPos(p.pos); }
        static StopPacket decode(FriendlyByteBuf b) { return new StopPacket(b.readBlockPos()); }
        static void handle(StopPacket p, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer sender = ctx.get().getSender();
            if (sender != null && validSpeaker(sender, p.pos)) {
                ServerLevel level = (ServerLevel) sender.level();
                StopMusicPacket packet = new StopMusicPacket(p.pos);
                CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        p.pos.getX() + 0.5, p.pos.getY() + 0.5, p.pos.getZ() + 0.5,
                        32.0, level.dimension())), packet);
            }
            ctx.get().setPacketHandled(true);
        }
    }

    public static class MusicPacket {
        private final BlockPos pos; private final String name; private final byte[] data;
        public MusicPacket(BlockPos pos, String name, byte[] data) {
            this.pos=pos; this.name=name; this.data=data;
        }
        static void encode(MusicPacket p, FriendlyByteBuf b) {
            b.writeBlockPos(p.pos); b.writeUtf(p.name,64); b.writeByteArray(p.data);
        }
        static MusicPacket decode(FriendlyByteBuf b) {
            return new MusicPacket(b.readBlockPos(),b.readUtf(64),b.readByteArray(MAX_FILE_BYTES));
        }
        static void handle(MusicPacket p, Supplier<NetworkEvent.Context> ctx) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> SpeakerAudio.play(p.pos,p.data));
            ctx.get().setPacketHandled(true);
        }
    }

    public static class StopMusicPacket {
        private final BlockPos pos;
        public StopMusicPacket(BlockPos pos) { this.pos=pos; }
        static void encode(StopMusicPacket p,FriendlyByteBuf b) { b.writeBlockPos(p.pos); }
        static StopMusicPacket decode(FriendlyByteBuf b) { return new StopMusicPacket(b.readBlockPos()); }
        static void handle(StopMusicPacket p,Supplier<NetworkEvent.Context> ctx) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> SpeakerAudio.stop(p.pos));
            ctx.get().setPacketHandled(true);
        }
    }
}
