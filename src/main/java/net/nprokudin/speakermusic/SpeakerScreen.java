package net.nprokudin.speakermusic;

import java.awt.FileDialog;
import java.awt.Frame;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class SpeakerScreen extends Screen {
    private final BlockPos pos;
    private String status = "Choose a WAV audio file";

    public SpeakerScreen(BlockPos pos) {
        super(Component.literal("Speaker"));
        this.pos = pos;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        addRenderableWidget(Button.builder(Component.literal("Choose WAV file"), b -> chooseFile())
                .bounds(cx - 100, height / 2 - 25, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Stop music"), b -> {
            NetworkHandler.CHANNEL.sendToServer(new NetworkHandler.StopPacket(pos));
            status = "Stop requested";
        }).bounds(cx - 100, height / 2 + 5, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(cx - 100, height / 2 + 35, 200, 20).build());
    }

    private void chooseFile() {
        try {
            FileDialog dialog = new FileDialog((Frame) null, "Choose a WAV file for the speaker",
                    FileDialog.LOAD);
            dialog.setFilenameFilter((directory, name) ->
                    name.toLowerCase(Locale.ROOT).endsWith(".wav"));
            dialog.setVisible(true);

            String selectedName = dialog.getFile();
            String selectedDirectory = dialog.getDirectory();
            dialog.dispose();

            if (selectedName == null || selectedDirectory == null) {
                status = "File selection cancelled";
                return;
            }

            File file = new File(selectedDirectory, selectedName);
            if (!file.isFile() || !file.canRead()) {
                status = "Cannot access selected file";
                return;
            }

            long size = Files.size(file.toPath());
            if (size > NetworkHandler.MAX_FILE_BYTES || size < 44) {
                status = "File must be a WAV under 1 MB";
                return;
            }

            byte[] bytes = Files.readAllBytes(file.toPath());
            NetworkHandler.CHANNEL.sendToServer(
                    new NetworkHandler.UploadPacket(pos, file.getName(), bytes));
            status = "Sending " + file.getName();
        } catch (Exception ex) {
            String message = ex.getMessage();
            status = "File error: " + (message == null || message.isBlank()
                    ? ex.getClass().getSimpleName() : message);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 65, 0xFFFFFF);
        graphics.drawCenteredString(font, status, width / 2, height / 2 - 45, 0xBBBBBB);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
