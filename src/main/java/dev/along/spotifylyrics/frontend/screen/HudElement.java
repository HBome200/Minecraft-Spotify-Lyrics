package dev.along.spotifylyrics.frontend.screen;

import dev.along.spotifylyrics.frontend.screen.ElementType;

public class HudElement {
    private ElementType elementType;

    private int x;
    private int y;

    private int height;
    private int width;

    private boolean visible;

    public HudElement(ElementType elementType, int x, int y, int height, int width, boolean visible) {
        this.elementType = elementType;
        this.x = x;
        this.y = y;
        this.height = height;
        this.width = width;
        this.visible = visible;
    }

}
