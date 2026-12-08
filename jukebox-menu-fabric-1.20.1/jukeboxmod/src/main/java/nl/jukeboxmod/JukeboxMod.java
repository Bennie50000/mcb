package nl.jukeboxmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JukeboxMod implements ModInitializer {
    public static final String MOD_ID = "jukeboxmod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final Block MUSIC_PLAYER = new MusicPlayerBlock(FabricBlockSettings.copyOf(Blocks.JUKEBOX));
    public static final Item MUSIC_PLAYER_ITEM = new BlockItem(MUSIC_PLAYER, new FabricItemSettings());

    public static Identifier id(String path) {
        return new Identifier(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Registry.register(Registries.BLOCK, id("music_player"), MUSIC_PLAYER);
        Registry.register(Registries.ITEM, id("music_player"), MUSIC_PLAYER_ITEM);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.REDSTONE).register(entries -> entries.add(MUSIC_PLAYER_ITEM));

        TrackLibrary.init();
        ServerNetworking.register();
    }
}
