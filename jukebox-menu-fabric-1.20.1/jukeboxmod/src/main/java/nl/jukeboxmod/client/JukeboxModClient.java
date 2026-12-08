package nl.jukeboxmod.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

public class JukeboxModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientNetworking.register();
        ClientTickEvents.END_CLIENT_TICK.register(PlaybackManager::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> PlaybackManager.stopAll());
    }
}
