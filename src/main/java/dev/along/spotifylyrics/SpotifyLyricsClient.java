package dev.along.spotifylyrics;

import com.mojang.blaze3d.platform.InputConstants;
import dev.along.spotifylyrics.frontend.screen.HudRenderer;
import dev.along.spotifylyrics.frontend.screen.LyricsEditorScreen;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import dev.along.spotifylyrics.backend.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.freedesktop.dbus.connections.impl.DBusConnection;
import org.freedesktop.dbus.connections.impl.DBusConnectionBuilder;
import org.freedesktop.dbus.exceptions.DBusException;
import org.freedesktop.dbus.interfaces.DBus;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.util.List;


public class SpotifyLyricsClient implements ClientModInitializer {

    private static String previousLyric = "";
    private static String currentLyric = "Spotify Lyrics";
    private static String nextLyric = "";

    private static final int MARGIN = 15;
    private static final int LINE_SPACING = 18;
    private static LyricsLine currentLine;
    public static MusicManager spotifyManager;
    private static LyricsManager lyricsManager;
    private static List<LyricsLine> lyrics;
    private static String currentTrack = "";
    public static final String MOD_ID = "spotify-lyrics";
    private String osName;
    private static int currentIndex;
    private static KeyMapping openEditorKey;
    private static long currentPosition = 0;
    private static long currentDuration = 0;
    private boolean isLinux() {
        return osName.contains("linux")
                || osName.contains("nix")
                || osName.contains("nux");
    }

    @Override
    public void onInitializeClient() {
        try {
            osName = System.getProperty("os.name", "").toLowerCase();

            if (osName.contains("win")) {
                spotifyManager = new WindowsMusicManager();
            } else if (isLinux()) {
                spotifyManager = new LinuxMusicManager();
            } else {
                throw new UnsupportedOperationException(
                        "Unsupported operating system: " + osName
                );
            }


            lyricsManager = new LyricsManager();
        } catch (DBusException e) {
            System.err.println("Spotify lyrics, could not connect via DBus to Spotify");
            spotifyManager = null;
            lyricsManager = new LyricsManager();
        } catch (Exception e) {
            System.err.println("Spotify Lyrics: failed to initialize");
            spotifyManager = null;
            lyricsManager = new LyricsManager();
        }

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(
                        SpotifyLyricsClient.MOD_ID,
                        "spotifylyrics"
                ),
                SpotifyLyricsClient::renderLyrics

        );
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "progress_bar"),
                SpotifyLyricsClient::renderProgressBar
        );

        openEditorKey = KeyMappingHelper.registerKeyMapping(createEditorKeyMapping());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            if (osName != null && osName.contains("nix")) {
                boolean isOpen = !(spotifyManager == null);
                if (!isOpen) {
                    String targetSessionService = "org.mpris.MediaPlayer2.spotify";

                    try (DBusConnection connection = DBusConnectionBuilder.forSessionBus().build()) {
                        DBus dbus = connection.getRemoteObject("org.freedesktop.DBus", "/", DBus.class);
                        isOpen = dbus.NameHasOwner(targetSessionService);
                        if (isOpen) {
                            spotifyManager = new LinuxMusicManager();
                            System.out.println("Created Spotify manager");
                        }
                    } catch (DBusException | IOException e) {

                    } catch (Exception e) {
                        System.err.println("Spotify lyrics, could not connect via DBus to Spotify");
                    }
                }
            }

            while (openEditorKey.consumeClick()) {
                openEditorScreen(client, new LyricsEditorScreen(Component.literal("Lyrics HUD Editor")));
            }

            if (spotifyManager == null) {
                return;
            }

            String artist;
            String title;

            try {
                artist = spotifyManager.getArtist();
                title = spotifyManager.getTitle();
            } catch (Exception e) {
                resetPlayback();
                return;
            }

            if (artist == null || artist.isBlank()
                    || title == null || title.isBlank()) {
                resetPlayback();
                return;
            }

            String track = artist + " - " + title;
            currentPosition = spotifyManager.getPosition();
            currentDuration = spotifyManager.getDuration();
            if (!track.equals(currentTrack)) {
                currentTrack = track;

                System.out.println("SONG CHANGED: " + currentTrack);
                try {
                    byte[] imageBytes = spotifyManager.getArtBytes();
                    HudRenderer.setArtwork(imageBytes);
                } catch (Throwable e) {
                    System.err.println("Spotify Lyrics: failed to retrieve album artwork");
                    e.printStackTrace();
                }

                currentLine = null;

                clearLyrics();

                try {
                    HttpResponse<String> response = lyricsManager.fetchLyrics(
                            artist,
                            title,
                            spotifyManager.getAlbum(),
                            spotifyManager.getDuration()
                    );

                    String syncedLyrics =
                            lyricsManager.getSyncedLyrics(response);

                    lyrics = lyricsManager.parseLyrics(syncedLyrics);

                    System.out.println("Lyrics lines: " + lyrics.size());

                } catch (Exception e) {
                    e.printStackTrace();
                    lyrics = null;
                }

                return;
            }

            if (lyrics == null || lyrics.isEmpty()) {
                return;
            }

            long position = spotifyManager.getPosition();


            currentIndex =
                    lyricsManager.getCurrentLineIndex(lyrics, position);

            if (currentIndex == -1) {
                return;
            }

            LyricsLine current = lyrics.get(currentIndex);

            if (currentLine == null ||
                    current.getTimeStamp() != currentLine.getTimeStamp()) {

                currentLine = current;

                String previous =
                        currentIndex > 0
                                ? lyrics.get(currentIndex - 1).getText()
                                : "";

                String next =
                        currentIndex < lyrics.size() - 1
                                ? lyrics.get(currentIndex + 1).getText()
                                : "";

                setLyrics(
                        previous,
                        current.getText(),
                        next
                );

                System.out.println(
                        "LYRIC [" + position + "ms]: "
                                + current.getText()
                );
            }
        });
    }

    private static KeyMapping createEditorKeyMapping() {
        InputConstants.Type keyType;
        try {
            // Minecraft 26.3+ (SDL3)
            keyType = InputConstants.Type.valueOf("KEYBOARD");
        } catch (IllegalArgumentException e) {
            // Minecraft 26.1 - 26.2 (GLFW)
            keyType = InputConstants.Type.valueOf("KEYSYM");
        }

        int upKeyCode;
        try {
            upKeyCode = InputConstants.class.getField("KEY_UP").getInt(null);
        } catch (ReflectiveOperationException e) {
            upKeyCode = 265;
        }

        return new KeyMapping(
                "Lyrics Editor HUD",
                keyType,
                upKeyCode,
                KeyMapping.Category.MISC
        );
    }

    private static void openEditorScreen(Minecraft client, Screen screen) {
        try {
            Minecraft.class.getMethod("setScreenAndShow", Screen.class).invoke(client, screen);
        } catch (ReflectiveOperationException e) {
            try {
                Minecraft.class.getMethod("setScreen", Screen.class).invoke(client, screen);
            } catch (ReflectiveOperationException ex) {
                ex.printStackTrace();
            }
        }
    }


    private static void renderLyrics(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        int x = MARGIN;
        int y = MARGIN;

        if (LyricsEditorScreen.isTrackTitleOpen) {
            graphics.text(
                    minecraft.font,
                    spotifyManager.getTitle(),
                    x,
                    y,
                    0xFFFFFFFF,
                    true
            );
            y += 16;
        }

        if (LyricsEditorScreen.isArtistOpen) {
            graphics.text(
                    minecraft.font,
                    spotifyManager.getArtist(),
                    x,
                    y,
                    0xFFFFFFFF,
                    true
            );
            y += 16;
        }

        if (LyricsEditorScreen.isAlbumArtOpen) {
            int offset = 0;

            if (LyricsEditorScreen.isArtistOpen) {
                offset += 16;
            }
            if (LyricsEditorScreen.isTrackTitleOpen) {
                offset += 16;
            }

            HudRenderer.renderAlbumArt(graphics, offset);
            y += HudRenderer.getImageHeight() + 8;
        }

        if (LyricsEditorScreen.isLyricsOpen) {
            if (!previousLyric.isEmpty()) {
                graphics.text(
                        minecraft.font,
                        previousLyric,
                        x,
                        y,
                        0x99FFFFFF,
                        true
                );
            }

            graphics.text(
                    minecraft.font,
                    currentLyric,
                    x,
                    y + LINE_SPACING,
                    0xFFFFFFFF,
                    true
            );

            if (!nextLyric.isEmpty()) {
                graphics.text(
                        minecraft.font,
                        nextLyric,
                        x,
                        y + LINE_SPACING * 2,
                        0x99FFFFFF,
                        true
                );
            }
        }
    }

    private static void renderProgressBar(
            GuiGraphicsExtractor graphics,
            DeltaTracker deltaTracker
    ) {
        if (!LyricsEditorScreen.isProgressBarOpen) {
            return;
        }
        int offset = 0;
        if(LyricsEditorScreen.isTrackTitleOpen) { offset += 16; }
        if(LyricsEditorScreen.isArtistOpen) {offset += 16; }
        if(LyricsEditorScreen.isAlbumArtOpen) {offset += HudRenderer.getImageHeight() + 8; }
        offset += 8;

        HudRenderer.renderProgressBar(
                graphics,
                MARGIN,
                offset,
                currentPosition,
                currentDuration
        );
    }

    public static void setLyrics(String previous, String current, String next) {
        previousLyric = previous != null ? previous : "";
        currentLyric = current != null ? current : "";
        nextLyric = next != null ? next : "";
    }

    public static void clearLyrics() {
        previousLyric = "";
        currentLyric = "";
        nextLyric = "";
    }

    public static void removeLyrics() {
        clearLyrics();
    }

    public static String getPreviousLyric() {
        return previousLyric;
    }

    public static String getCurrentLyric() {
        return currentLyric;
    }

    public static String getNextLyric() {
        return SpotifyLyricsClient.nextLyric;
    }
    private static void resetPlayback() {
        currentTrack = "";
        currentLine = null;
        lyrics = null;
        currentIndex = -1;

        clearLyrics();
        HudRenderer.clearArtwork();
    }
}

