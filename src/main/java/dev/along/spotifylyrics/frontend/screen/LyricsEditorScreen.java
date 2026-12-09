package dev.along.spotifylyrics.frontend.screen;

import dev.along.spotifylyrics.backend.LinuxMusicManager;
import dev.along.spotifylyrics.backend.MusicManager;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import dev.along.spotifylyrics.SpotifyLyricsClient;

import java.util.Optional;

public class LyricsEditorScreen extends Screen {

    private boolean isToolboxOpen = false;

    private static boolean isLyricsOpen = true;
    private static boolean isAlbumArtOpen = false;
    private static boolean isTrackTitleOpen = false;
    private static boolean isArtistOpen = false;
    private static boolean isBackgroundOpen = false;
    private static boolean isProgressBarOpen = false;



    protected void init() {

        super.init();

        int padding = 0; //Variable padding to change the toolbox position
        int buttonWidth = 100;
        int buttonHeight = 20;

        int spacing = 2; //spacing between the buttons

        int topRightX = this.width - buttonWidth - padding;
        int currentY = padding;

        String mainButtonText = isToolboxOpen ? "Close Toolbox" : "Open Toolbox";

        Button toolboxButton = Button.builder(Component.literal(mainButtonText), button -> {
            isToolboxOpen = !isToolboxOpen;
            this.clearWidgets();
            this.rebuildWidgets();
            this.init();
        }).bounds(topRightX, currentY, buttonWidth, buttonHeight)
                .build();
        this.addRenderableWidget(toolboxButton);

        if(isToolboxOpen) {

            currentY += buttonHeight + spacing;
            String lyricsButtonText = isLyricsOpen ? "Remove Lyrics" : "Add Lyrics";
            Button lyricsDisplayButton = Button.builder(Component.literal(lyricsButtonText), button -> {
                        if (this.minecraft != null && this.minecraft.player != null) {
                            //this.minecraft.player.connection.sendChat("Lyrics Display Button Clicked");
                            if(isLyricsOpen) {
                                SpotifyLyricsClient.removeLyrics();
                            }
                            else {
                                SpotifyLyricsClient.setLyrics(SpotifyLyricsClient.getPreviousLyric(), SpotifyLyricsClient.getCurrentLyric(), SpotifyLyricsClient.getNextLyric());
                            }
                            isLyricsOpen = !isLyricsOpen;
                            this.clearWidgets();
                            this.init();
                        }
                    }).bounds(topRightX - buttonWidth,  currentY, buttonWidth, buttonHeight)
                    .build();
            this.addRenderableWidget(lyricsDisplayButton);

            currentY += buttonHeight + spacing;
            String albumArtButtonText = isAlbumArtOpen ? "Remove Album Art" : "Add Album Art";
            Button albumArtButton = Button.builder(Component.literal(albumArtButtonText), button -> {
                if (this.minecraft != null && this.minecraft.player != null) {
                    //this.minecraft.player.connection.sendChat("Album Art Button Clicked");
                    isAlbumArtOpen = !isAlbumArtOpen;
                    this.clearWidgets();
                    this.init();
                }
            }).bounds(topRightX - buttonWidth, currentY, buttonWidth, buttonHeight)
                    .build();
            this.addRenderableWidget(albumArtButton);

            currentY += buttonHeight + spacing;
            String trackTitleButtonText = isTrackTitleOpen ? "Remove Track Title" : "Add Track Title";
            Button trackTitleButton = Button.builder(Component.literal(trackTitleButtonText), button -> {
                if (this.minecraft != null && this.minecraft.player != null) {
                    //this.minecraft.player.connection.sendChat("Track Title Button Clicked");
                    isTrackTitleOpen = !isTrackTitleOpen;
                    this.clearWidgets();
                    this.init();
                }
            }).bounds(topRightX - buttonWidth, currentY, buttonWidth, buttonHeight)
                    .build();
            this.addRenderableWidget(trackTitleButton);

            currentY += buttonHeight + spacing;
            String artistButtonText = isArtistOpen ? "Remove Artist" : "Add Artist";
            Button artistButton = Button.builder(Component.literal(artistButtonText), button -> {
                if (this.minecraft != null && this.minecraft.player != null) {
                    //this.minecraft.player.connection.sendChat("Artist Button Clicked");
                    isArtistOpen = !isArtistOpen;
                    this.clearWidgets();
                    this.init();
                }
            }).bounds(topRightX - buttonWidth, currentY, buttonWidth, buttonHeight)
                    .build();
            this.addRenderableWidget(artistButton);

            currentY += buttonHeight + spacing;
            String backgroundButtonText = isBackgroundOpen ? "Remove Background" : "Add Background";
            Button backgroundButton = Button.builder(Component.literal(backgroundButtonText), button -> {
                if (this.minecraft != null && this.minecraft.player != null) {
                    //this.minecraft.player.connection.sendChat("Background Button Clicked");
                    isBackgroundOpen = !isBackgroundOpen;
                    this.clearWidgets();
                    this.init();
                }
            }).bounds(topRightX - buttonWidth, currentY, buttonWidth, buttonHeight)
                    .build();
            this.addRenderableWidget(backgroundButton);

            currentY += buttonHeight + spacing;
            String progressBarButtonText = isProgressBarOpen ? "Remove Progress Bar" : "Add Progress Bar";
            Button progressBarButton = Button.builder(Component.literal(progressBarButtonText), button -> {
                if (this.minecraft != null && this.minecraft.player != null) {
                    //this.minecraft.player.connection.sendChat("Progress Bar Button Clicked");
                    isProgressBarOpen = !isProgressBarOpen;
                    this.clearWidgets();
                    this.init();
                }
            }).bounds(topRightX - buttonWidth, currentY, buttonWidth, buttonHeight)
                    .build();
            this.addRenderableWidget(progressBarButton);


        }
    }
    public LyricsEditorScreen(Component title) {
        super(title);
    }

    @Override
    public Optional<GuiEventListener> getChildAt(double x, double y) {
        return super.getChildAt(x, y);
    }

    private void AddAlbumArt() {

    }
}
