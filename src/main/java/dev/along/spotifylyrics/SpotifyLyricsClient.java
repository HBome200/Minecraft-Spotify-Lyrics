package dev.along.spotifylyrics;

import com.mojang.blaze3d.platform.InputConstants;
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

import java.awt.*;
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
    private static MusicManager spotifyManager;
    private static LyricsManager lyricsManager;
    private static List<LyricsLine> lyrics;
    private static String currentTrack = "";
    public static final String MOD_ID = "spotify-lyrics";
    private String osName;
    private static int currentIndex;
    private static KeyMapping openEditorKey;
    @Override
    public void onInitializeClient() {
        try {
            osName = System.getProperty("os.name").toLowerCase();

            if (osName.contains("win")) {
                spotifyManager = new WindowsMusicManager();
            } else if (osName.contains("linux") || osName.contains("nix")
                    || osName.contains("nux") || osName.contains("mac")) {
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
        openEditorKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "Lyrics Editor HUD",
                InputConstants.Type.KEYSYM,
                265,
                KeyMapping.Category.MISC
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            if(osName.contains("nix")) {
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
                client.setScreenAndShow((Screen)new LyricsEditorScreen((Component)Component.literal("Lyrics HUD Editor")));            }
            String artist;
            String title;
            try {
                artist = spotifyManager.getArtist();
                title = spotifyManager.getTitle();
            } catch (Exception e) {
                clearLyrics();
                currentTrack = "";
                return;
            }

            if (artist == null || artist.isBlank()
                    || title == null || title.isBlank()) {
                return;
            }

            String track = artist + " - " + title;

            if (!track.equals(currentTrack)) {
                currentTrack = track;

                System.out.println("SONG CHANGED: " + currentTrack);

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
        })
        ;}
    private static void renderLyrics(
            GuiGraphicsExtractor graphics,
            DeltaTracker deltaTracker
    ) {
        Minecraft minecraft = Minecraft.getInstance();

        int x = MARGIN;
        int y = MARGIN;

        // Previous lyric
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

        // Current lyric
        graphics.text(
                minecraft.font,
                currentLyric,
                x,
                y + LINE_SPACING,
                0xFFFFFFFF,
                true
        );

        // Next lyric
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

    // ===== Backend API =====

    public static void setLyrics(
            String previous,
            String current,
            String next
    ) {
        previousLyric = previous;
        currentLyric = current;
        nextLyric = next;
    }
    public static String getPreviousLyric() {
        String previous =
                currentIndex > 0
                        ? lyrics.get(currentIndex - 1).getText()
                        : "";
        return previous;
    }
    public static String getCurrentLyric() {
        String current =
                currentIndex < lyrics.size()
                        ? lyrics.get(currentIndex).getText()
                        : "";

        return current;
    }
    public static String getNextLyric() {
        String next =
                currentIndex < lyrics.size() - 1
                        ? lyrics.get(currentIndex + 1).getText()
                        : "";

        return next;
    }

    public static void setCurrentLyric(String lyric) {
        currentLyric = lyric;
    }

    public static void removeLyrics() {
        clearLyrics();
    }

    public static void clearLyrics() {
        previousLyric = "";
        currentLyric = "";
        nextLyric = "";
    }
}