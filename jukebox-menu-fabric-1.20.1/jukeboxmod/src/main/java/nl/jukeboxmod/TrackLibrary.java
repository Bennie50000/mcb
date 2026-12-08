package nl.jukeboxmod;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.*;
import java.util.stream.Stream;

/** Server-kant: leest de mp3's uit config/jukebox/. */
public final class TrackLibrary {
    private TrackLibrary() {}

    public record Track(String id, String name, Path path, long size) {
        public TrackInfo info() {
            return new TrackInfo(id, name, size);
        }
    }

    private record Entry(long modified, Track track) {}

    private static Path dir;
    private static Map<Path, Entry> known = new HashMap<>();
    private static Map<String, Track> byId = new HashMap<>();

    public static void init() {
        dir = FabricLoader.getInstance().getConfigDir().resolve("jukebox");
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            JukeboxMod.LOGGER.error("Kan map {} niet aanmaken", dir, e);
        }
    }

    public static synchronized Track get(String id) {
        return byId.get(id);
    }

    /** Leest de map opnieuw in. Bestanden die niet veranderd zijn worden niet opnieuw gehasht. */
    public static synchronized List<Track> refresh() {
        List<Track> result = new ArrayList<>();
        Map<Path, Entry> newKnown = new HashMap<>();
        Map<String, Track> newById = new HashMap<>();

        try (Stream<Path> stream = Files.list(dir)) {
            List<Path> files = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".mp3"))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .toList();

            for (Path p : files) {
                try {
                    long size = Files.size(p);
                    long modified = Files.getLastModifiedTime(p).toMillis();
                    if (size <= 0 || size > Packets.MAX_FILE_SIZE) continue;

                    Entry entry = known.get(p);
                    if (entry == null || entry.modified != modified || entry.track.size() != size) {
                        String fileName = p.getFileName().toString();
                        String name = fileName.substring(0, fileName.length() - 4);
                        if (name.length() > 100) name = name.substring(0, 100);
                        entry = new Entry(modified, new Track(sha1(p), name, p, size));
                    }
                    newKnown.put(p, entry);
                    result.add(entry.track);
                    newById.putIfAbsent(entry.track.id(), entry.track);
                } catch (IOException e) {
                    JukeboxMod.LOGGER.warn("Kan {} niet lezen", p, e);
                }
            }
        } catch (IOException e) {
            JukeboxMod.LOGGER.error("Kan {} niet lezen", dir, e);
        }

        known = newKnown;
        byId = newById;
        return result;
    }

    private static String sha1(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            return HexFormat.of().formatHex(md.digest());
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
