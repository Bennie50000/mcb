package nl.jukeboxmod;

import net.minecraft.network.PacketByteBuf;

/** id = SHA-1 (hex) van het bestand, wordt ook als bestandsnaam in de client-cache gebruikt. */
public record TrackInfo(String id, String name, long size) {

    public void write(PacketByteBuf buf) {
        buf.writeString(id);
        buf.writeString(name);
        buf.writeVarLong(size);
    }

    public static TrackInfo read(PacketByteBuf buf) {
        return new TrackInfo(buf.readString(64), buf.readString(256), buf.readVarLong());
    }
}
