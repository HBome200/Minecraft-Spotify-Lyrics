package dev.along.spotifylyrics.frontend.screen;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

public class HudRenderer {
    private static final Identifier ARTWORK_ID = Identifier.fromNamespaceAndPath("spotify-lyrics", "album_art");

    private static int imageWidth = 64;
    private static int imageHeight = 64;

    public static boolean hasArtwork = false;

    public static void setArtwork(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            return;
        }
        try {
            BufferedImage bufferedImage = ImageIO.read(
                    new ByteArrayInputStream(imageBytes)
            );

            if (bufferedImage == null) {
                System.err.println("Unsupported album artwork format");
                return;
            }

            NativeImage image = new NativeImage(
                    bufferedImage.getWidth(),
                    bufferedImage.getHeight(),
                    false
            );

            for (int y = 0; y < bufferedImage.getHeight(); y++) {
                for (int x = 0; x < bufferedImage.getWidth(); x++) {
                    image.setPixel(
                            x,
                            y,
                            bufferedImage.getRGB(x, y)
                    );
                }
            }
            Minecraft minecraft = Minecraft.getInstance();
            if(hasArtwork) {
                minecraft.getTextureManager().release(ARTWORK_ID);
            }
            DynamicTexture texture = new DynamicTexture(() -> "spotify-lyrics-album-art", image);
            minecraft.getTextureManager().register(ARTWORK_ID, texture);
            hasArtwork = true;
            System.out.println("Album art registered");


        } catch (IOException e) {
            System.err.println("Failed to decode album artwork");
            e.printStackTrace();
        }

    }
    public static void renderAlbumArt(GuiGraphicsExtractor graphics) {
        if (!hasArtwork) {
            return;
        }

        // Position: 10, 10
        // Size: 64 x 64
        graphics.blit(
                ARTWORK_ID,
                10,
                10,
                10 + imageWidth,
                10 + imageHeight,
                0.0F,
                1.0F,
                0.0F,
                1.0F
        );
    }

    public static void clearArtwork() {
        if (hasArtwork) {
            Minecraft.getInstance()
                    .getTextureManager()
                    .release(ARTWORK_ID);

            hasArtwork = false;
        }
    }

    public static int getImageHeight() {
        return imageHeight;
    }

    public static void setImageHeight(int imageHeight) {
        HudRenderer.imageHeight = imageHeight;
    }

    public static int getImageWidth() {
        return imageWidth;
    }

    public static void setImageWidth(int imageWidth) {
        HudRenderer.imageWidth = imageWidth;
    }

}
