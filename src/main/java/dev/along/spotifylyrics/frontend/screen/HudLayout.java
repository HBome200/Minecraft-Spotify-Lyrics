package dev.along.spotifylyrics.frontend.screen;

import java.lang.annotation.ElementType;
import java.util.ArrayList;
import java.util.List;

public class HudLayout {
    private List<HudElement> elements = new ArrayList<>();

    public List<HudElement> getElements() {
        return elements;
    }
    public void addElement(HudElement e) {
        elements.add(e);
    }
    public void removeElement(HudElement e) {
        elements.remove(e);
    }
}
