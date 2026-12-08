package nl.jukeboxmod.client;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Bewaart gedownloade mp3's in .minecraft/jukeboxmod-cache/<sha1>.mp3 */
public final class TrackCache {
    private TrackCache() {}

    private static final Path DIR = FabricLoader.getInstance().getGameDir().resolve("jukeboxmod-cache");

    public static Path path(String id) {
        return DIR.resolve(id + ".mp3");
    }

    public static boolean has(String id) {
        return Files.isRegularFile(path(id));
    }

    public static void store(String id, byte[] data) throws IOException {
        Files.createDirectories(DIR);
        Path tmp = DIR.resolve(id + ".part");
        Files.write(tmp, data);
        Files.move(tmp, path(id), StandardCopyOption.REPLACE_EXISTING);
    }
}
