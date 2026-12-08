package nl.jukeboxmod;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.List;

public final class ServerNetworking {
    private ServerNetworking() {}

    /** Spelers binnen deze afstand krijgen te horen dat er muziek start of stopt. */
    private static final double NOTIFY_RADIUS = 64.0;
    /** Max afstand (in blokken, kwadraat) tussen speler en muziekspeler om hem te bedienen. */
    private static final double MAX_USE_DISTANCE_SQ = 8.0 * 8.0;

    public static void register() {
        // Let op: de handlers draaien op de netwerk-thread. Eerst de data lezen, dan server.execute().
        ServerPlayNetworking.registerGlobalReceiver(Packets.PLAY_REQUEST, (server, player, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            String id = buf.readString(64);
            server.execute(() -> {
                if (!canUse(player, pos)) return;
                TrackLibrary.Track track = TrackLibrary.get(id);
                if (track == null) return;

                broadcast(player.getServerWorld(), pos, Packets.PLAY, out -> {
                    out.writeBlockPos(pos);
                    track.info().write(out);
                });
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(Packets.STOP_REQUEST, (server, player, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            server.execute(() -> {
                if (!canUse(player, pos)) return;
                broadcast(player.getServerWorld(), pos, Packets.STOP, out -> out.writeBlockPos(pos));
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(Packets.FILE_REQUEST, (server, player, handler, buf, responseSender) -> {
            String id = buf.readString(64);
            int index = buf.readVarInt();
            server.execute(() -> sendChunk(player, id, index));
        });
    }

    public static void sendOpenMenu(ServerPlayerEntity player, BlockPos pos) {
        List<TrackLibrary.Track> tracks = TrackLibrary.refresh();
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBlockPos(pos);
        buf.writeVarInt(tracks.size());
        for (TrackLibrary.Track track : tracks) {
            track.info().write(buf);
        }
        ServerPlayNetworking.send(player, Packets.OPEN_MENU, buf);
    }

    private static boolean canUse(ServerPlayerEntity player, BlockPos pos) {
        return player.getServerWorld().getBlockState(pos).isOf(JukeboxMod.MUSIC_PLAYER)
                && player.squaredDistanceTo(Vec3d.ofCenter(pos)) <= MAX_USE_DISTANCE_SQ;
    }

    private static void broadcast(ServerWorld world, BlockPos pos, net.minecraft.util.Identifier channel,
                                  java.util.function.Consumer<PacketByteBuf> writer) {
        for (ServerPlayerEntity target : PlayerLookup.around(world, Vec3d.ofCenter(pos), NOTIFY_RADIUS)) {
            PacketByteBuf out = PacketByteBufs.create();
            writer.accept(out);
            ServerPlayNetworking.send(target, channel, out);
        }
    }

    private static void sendChunk(ServerPlayerEntity player, String id, int index) {
        TrackLibrary.Track track = TrackLibrary.get(id);
        if (track == null || index < 0) return;

        try (RandomAccessFile file = new RandomAccessFile(track.path().toFile(), "r")) {
            long length = file.length();
            int total = (int) ((length + Packets.CHUNK_SIZE - 1) / Packets.CHUNK_SIZE);
            if (index >= total) return;

            long offset = (long) index * Packets.CHUNK_SIZE;
            byte[] data = new byte[(int) Math.min(Packets.CHUNK_SIZE, length - offset)];
            file.seek(offset);
            file.readFully(data);

            PacketByteBuf out = PacketByteBufs.create();
            out.writeString(id);
            out.writeVarInt(index);
            out.writeVarInt(total);
            out.writeByteArray(data);
            ServerPlayNetworking.send(player, Packets.FILE_CHUNK, out);
        } catch (IOException e) {
            JukeboxMod.LOGGER.warn("Kan {} niet versturen", track.path(), e);
        }
    }
}
