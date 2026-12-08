package nl.jukeboxmod.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import nl.jukeboxmod.TrackInfo;

import java.util.List;

public class MusicPlayerScreen extends Screen {
    private static final int PER_PAGE = 6;
    private static final int WIDTH = 220;
    private static final int TOP = 34;

    private final BlockPos pos;
    private final List<TrackInfo> tracks;
    private int page = 0;
    private int pages = 1;
    private int navY;

    public MusicPlayerScreen(BlockPos pos, List<TrackInfo> tracks) {
        super(Text.translatable("screen.jukeboxmod.title"));
        this.pos = pos;
        this.tracks = tracks;
    }

    @Override
    protected void init() {
        rebuild();
    }

    private void rebuild() {
        clearChildren();
        int x = (width - WIDTH) / 2;

        pages = Math.max(1, (tracks.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        int start = page * PER_PAGE;

        for (int i = 0; i < PER_PAGE && start + i < tracks.size(); i++) {
            TrackInfo track = tracks.get(start + i);
            Text label = Text.literal(textRenderer.trimToWidth(track.name(), WIDTH - 12));
            addDrawableChild(ButtonWidget.builder(label, button -> {
                ClientNetworking.sendPlay(pos, track.id());
                close();
            }).dimensions(x, TOP + i * 22, WIDTH, 20).build());
        }

        navY = TOP + PER_PAGE * 22 + 4;

        ButtonWidget prev = ButtonWidget.builder(Text.literal("<"), button -> {
            page--;
            rebuild();
        }).dimensions(x, navY, 40, 20).build();
        prev.active = page > 0;

        ButtonWidget next = ButtonWidget.builder(Text.literal(">"), button -> {
            page++;
            rebuild();
        }).dimensions(x + WIDTH - 40, navY, 40, 20).build();
        next.active = page < pages - 1;

        ButtonWidget stop = ButtonWidget.builder(Text.translatable("screen.jukeboxmod.stop"), button -> {
            ClientNetworking.sendStop(pos);
            close();
        }).dimensions(x + 44, navY, WIDTH - 88, 20).build();

        addDrawableChild(prev);
        addDrawableChild(stop);
        addDrawableChild(next);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 16, 0xFFFFFF);
        if (tracks.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.jukeboxmod.empty"), width / 2, TOP + 8, 0xAAAAAA);
        } else {
            context.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.jukeboxmod.page", page + 1, pages), width / 2, navY + 26, 0xAAAAAA);
        }
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
