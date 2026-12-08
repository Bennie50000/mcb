package nl.jukeboxmod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import nl.jukeboxmod.JukeboxMod;
import nl.jukeboxmod.Packets;
import nl.jukeboxmod.TrackInfo;

import java.io.ByteArrayOutputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.Map;
import java.util.regex.Pattern;

/** Houdt bij welke muziekspelers nu spelen, wat er nog gedownload wordt en regelt het volume. */
public final class PlaybackManager {
    private PlaybackManager() {}

    /** Op deze afstand (blokken) is het geluid niet meer te horen. */
    private static final double RANGE = 48.0;
    /** Tot deze afstand speelt het op vol volume. */
    private static final double FULL_VOLUME_DISTANCE = 4.0;
    private static final Pattern ID_PATTERN = Pattern.compile("[0-9a-f]{40}");

    private static final Map<BlockPos, Mp3Player> active = new HashMap<>();
    private static final Map<BlockPos, TrackInfo> pending = new HashMap<>();
    private static final Map<String, Download> downloads = new HashMap<>();
    private static World lastWorld;

    private static final class Download {
        final ByteArrayOutputStream data = new ByteArrayOutputStream();
        int nextIndex = 0;
    }

    public static void play(BlockPos pos, TrackInfo info) {
        if (!ID_PATTERN.matcher(info.id()).matches()) return;
        if (info.size() <= 0 || info.size() > Packets.MAX_FILE_SIZE) return;

        stop(pos);

        if (TrackCache.has(info.id())) {
            start(pos, info);
            return;
        }

        pending.put(pos, info);
        if (!downloads.containsKey(info.id())) {
            downloads.put(info.id(), new Download());
            ClientNetworking.sendFileRequest(info.id(), 0);
        }
    }

    public static void stop(BlockPos pos) {
        pending.remove(pos);
        Mp3Player player = active.remove(pos);
        if (player != null) player.stop();
    }

    public static void stopAll() {
        for (Mp3Player player : active.values()) player.stop();
        active.clear();
        pending.clear();
        downloads.clear();
    }

    public static void onChunk(String id, int index, int total, byte[] data) {
        Download download = downloads.get(id);
        if (download == null || index != download.nextIndex) return;

        if (total <= 0 || total > Packets.MAX_FILE_SIZE / Packets.CHUNK_SIZE + 1
                || download.data.size() + data.length > Packets.MAX_FILE_SIZE) {
            abortDownload(id);
            return;
        }

        download.data.write(data, 0, data.length);
        download.nextIndex++;

        if (download.nextIndex < total) {
            ClientNetworking.sendFileRequest(id, download.nextIndex);
            return;
        }

        downloads.remove(id);
        byte[] bytes = download.data.toByteArray();
        try {
            if (!sha1(bytes).equals(id)) {
                JukeboxMod.LOGGER.warn("Gedownload bestand {} is beschadigd, genegeerd", id);
                dropPending(id);
                return;
            }
            TrackCache.store(id, bytes);
        } catch (Exception e) {
            JukeboxMod.LOGGER.warn("Kan {} niet opslaan", id, e);
            dropPending(id);
            return;
        }

        Iterator<Map.Entry<BlockPos, TrackInfo>> it = pending.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, TrackInfo> entry = it.next();
            if (entry.getValue().id().equals(id)) {
                it.remove();
                start(entry.getKey(), entry.getValue());
            }
        }
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            if (!active.isEmpty() || !pending.isEmpty() || !downloads.isEmpty()) stopAll();
            lastWorld = null;
            return;
        }
        if (lastWorld != null && lastWorld != client.world) {
            stopAll(); // andere dimensie of wereld
        }
        lastWorld = client.world;

        Iterator<Map.Entry<BlockPos, Mp3Player>> it = active.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Mp3Player> entry = it.next();
            BlockPos pos = entry.getKey();
            Mp3Player player = entry.getValue();

            boolean blockGone = client.world.isChunkLoaded(pos)
                    && !client.world.getBlockState(pos).isOf(JukeboxMod.MUSIC_PLAYER);
            if (player.isFinished() || blockGone) {
                player.stop();
                it.remove();
                continue;
            }
            player.setVolume(volumeFor(client, pos));
        }
    }

    private static void start(BlockPos pos, TrackInfo info) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return;

        Mp3Player player = new Mp3Player(TrackCache.path(info.id()));
        player.setVolume(volumeFor(client, pos));
        active.put(pos, player);
        player.start();
    }

    private static void abortDownload(String id) {
        downloads.remove(id);
        dropPending(id);
    }

    private static void dropPending(String id) {
        pending.values().removeIf(info -> info.id().equals(id));
    }

    private static float volumeFor(MinecraftClient client, BlockPos pos) {
        double distance = client.player.getPos().distanceTo(Vec3d.ofCenter(pos));
        double attenuation = distance <= FULL_VOLUME_DISTANCE
                ? 1.0
                : Math.max(0.0, 1.0 - (distance - FULL_VOLUME_DISTANCE) / (RANGE - FULL_VOLUME_DISTANCE));
        float master = client.options.getSoundVolume(SoundCategory.MASTER)
                * client.options.getSoundVolume(SoundCategory.RECORDS);
        return (float) (attenuation * attenuation) * master;
    }

    private static String sha1(byte[] data) throws java.security.NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
    }
}
