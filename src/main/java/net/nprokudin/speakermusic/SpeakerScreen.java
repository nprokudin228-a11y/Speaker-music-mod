package net.nprokudin.speakermusic;

import java.io.File;
import java.nio.file.Files;
import javax.swing.JFileChooser;
import javax.swing.SwingUtilities;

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
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Choose a WAV file for the speaker");
            chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("WAV audio (*.wav)", "wav"));
            if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                File file = chooser.getSelectedFile();
                long size = Files.size(file.toPath());
                if (size > NetworkHandler.MAX_FILE_BYTES || size < 44) {
                    status = "File must be a WAV under 1 MB";
                    return;
                }
                byte[] bytes = Files.readAllBytes(file.toPath());
                NetworkHandler.CHANNEL.sendToServer(
                        new NetworkHandler.UploadPacket(pos, file.getName(), bytes));
                status = "Sending " + file.getName();
            }
        } catch (Exception ex) {
            status = "Could not read file: " + ex.getMessage();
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
