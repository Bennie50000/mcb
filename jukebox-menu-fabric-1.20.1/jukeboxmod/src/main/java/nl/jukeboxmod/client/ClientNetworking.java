package nl.jukeboxmod.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.BlockPos;
import nl.jukeboxmod.Packets;
import nl.jukeboxmod.TrackInfo;

import java.util.ArrayList;
import java.util.List;

public final class ClientNetworking {
    private ClientNetworking() {}

    public static void register() {
        // De handlers draaien op de netwerk-thread: eerst de data lezen, dan client.execute().
        ClientPlayNetworking.registerGlobalReceiver(Packets.OPEN_MENU, (client, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            int count = buf.readVarInt();
            if (count < 0 || count > 5000) return;
            List<TrackInfo> tracks = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                tracks.add(TrackInfo.read(buf));
            }
            client.execute(() -> client.setScreen(new MusicPlayerScreen(pos, tracks)));
        });

        ClientPlayNetworking.registerGlobalReceiver(Packets.PLAY, (client, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            TrackInfo info = TrackInfo.read(buf);
            client.execute(() -> PlaybackManager.play(pos, info));
        });

        ClientPlayNetworking.registerGlobalReceiver(Packets.STOP, (client, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            client.execute(() -> PlaybackManager.stop(pos));
        });

        ClientPlayNetworking.registerGlobalReceiver(Packets.FILE_CHUNK, (client, handler, buf, responseSender) -> {
            String id = buf.readString(64);
            int index = buf.readVarInt();
            int total = buf.readVarInt();
            byte[] data = buf.readByteArray();
            client.execute(() -> PlaybackManager.onChunk(id, index, total, data));
        });
    }

    public static void sendPlay(BlockPos pos, String trackId) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBlockPos(pos);
        buf.writeString(trackId);
        ClientPlayNetworking.send(Packets.PLAY_REQUEST, buf);
    }

    public static void sendStop(BlockPos pos) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBlockPos(pos);
        ClientPlayNetworking.send(Packets.STOP_REQUEST, buf);
    }

    public static void sendFileRequest(String trackId, int index) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(trackId);
        buf.writeVarInt(index);
        ClientPlayNetworking.send(Packets.FILE_REQUEST, buf);
    }
}
