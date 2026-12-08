package nl.jukeboxmod;

import net.minecraft.util.Identifier;

public final class Packets {
    private Packets() {}

    // server -> client
    public static final Identifier OPEN_MENU = JukeboxMod.id("open_menu");
    public static final Identifier PLAY = JukeboxMod.id("play");
    public static final Identifier STOP = JukeboxMod.id("stop");
    public static final Identifier FILE_CHUNK = JukeboxMod.id("file_chunk");

    // client -> server
    public static final Identifier PLAY_REQUEST = JukeboxMod.id("play_request");
    public static final Identifier STOP_REQUEST = JukeboxMod.id("stop_request");
    public static final Identifier FILE_REQUEST = JukeboxMod.id("file_request");

    /** Grootte van een stukje bestand dat de server verstuurt (S2C-limiet is 1 MB). */
    public static final int CHUNK_SIZE = 256 * 1024;
    /** Maximale grootte van een mp3 (server en client). */
    public static final long MAX_FILE_SIZE = 64L * 1024 * 1024;
}
