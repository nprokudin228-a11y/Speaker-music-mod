package net.nprokudin.speakermusic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class SpeakerScreen extends Screen {
    private static final int PAGE_SIZE = 7;
    private final BlockPos pos;
    private Path currentDir;
    private final List<Path> entries = new ArrayList<>();
    private String status = "Choose a WAV file from your computer";
    private int page = 0;

    public SpeakerScreen(BlockPos pos) {
        super(Component.literal("Speaker"));
        this.pos = pos;
        this.currentDir = Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize();
    }

    @Override
    protected void init() {
        refreshEntries();
        int cx = width / 2;
        addRenderableWidget(Button.builder(Component.literal("Up one folder"), b -> {
            Path parent = currentDir.getParent();
            if (parent != null) {
                currentDir = parent;
                page = 0;
                refreshEntries();
                rebuildWidgets();
            }
        }).bounds(cx - 154, 38, 100, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Previous"), b -> {
            if (page > 0) { page--; refreshEntries(); rebuildWidgets(); }
        }).bounds(cx - 49, 38, 75, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"), b -> {
            if ((page + 1) * PAGE_SIZE < entries.size()) { page++; refreshEntries(); rebuildWidgets(); }
        }).bounds(cx + 31, 38, 75, 20).build());

        int start = page * PAGE_SIZE;
        int end = Math.min(entries.size(), start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            Path entry = entries.get(i);
            boolean directory = Files.isDirectory(entry);
            String name = entry.getFileName() == null ? entry.toString() : entry.getFileName().toString();
            String label = (directory ? "[Folder] " : "[File] ") + name;
            if (label.length() >  thirty()) label = label.substring(0, thirty() - 3) + "...";
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                if (directory) {
                    currentDir = entry;
                    page = 0;
                    refreshEntries();
                    rebuildWidgets();
                } else {
                    upload(entry);
                }
            }).bounds(cx - 154, 66 + (i - start) * 22, 308, 20).build());
        }

        addRenderableWidget(Button.builder(Component.literal("Stop music"), b -> {
            NetworkHandler.CHANNEL.sendToServer(new NetworkHandler.StopPacket(pos));
            status = "Stop requested";
        }).bounds(cx - 154, height - 48, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Refresh"), b -> {
            refreshEntries();
            rebuildWidgets();
        }).bounds(cx - 50, height - 48, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(cx + 56, height - 48, 98, 20).build());
    }

    private int thirty() { return 36; }

    private void refreshEntries() {
        entries.clear();
        try (Stream<Path> stream = Files.list(currentDir)) {
            stream.filter(p -> Files.isDirectory(p)
                            || p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".wav"))
                    .sorted(Comparator.comparing((Path p) -> !Files.isDirectory(p))
                            .thenComparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .forEach(entries::add);
        } catch (IOException | SecurityException ex) {
            status = "Cannot open this folder: " + ex.getClass().getSimpleName();
        }
    }

    private void upload(Path file) {
        try {
            if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
                status = "Cannot read selected file";
                return;
            }
            long size = Files.size(file);
            if (size > NetworkHandler.MAX_FILE_BYTES || size < 44) {
                status = "WAV must be between 44 bytes and 1 MB";
                return;
            }
            byte[] bytes = Files.readAllBytes(file);
            NetworkHandler.CHANNEL.sendToServer(
                    new NetworkHandler.UploadPacket(pos, file.getFileName().toString(), bytes));
            status = "Sending " + file.getFileName();
        } catch (Exception ex) {
            status = "File error: " + ex.getClass().getSimpleName();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        String path = currentDir.toString();
        if (path.length() > 65) path = "..." + path.substring(path.length() - 62);
        graphics.drawCenteredString(font, path, width / 2, 27, 0xBBBBBB);
        graphics.drawCenteredString(font, status, width / 2, height - 65, 0xFFFF55);
        if (entries.isEmpty()) {
            graphics.drawCenteredString(font, "No folders or WAV files here", width / 2, 90, 0xAAAAAA);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
