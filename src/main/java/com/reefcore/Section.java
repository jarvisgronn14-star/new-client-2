package com.reefcore;

public enum Section {
    COMBAT("Combat", "Trackers for fighting", 0xFFFF5C7A),
    GEAR("Gear", "Armor, items and effects", 0xFFFFB02E),
    HUD("HUD", "Live stats on screen", 0xFF3DA5FF),
    UTILITY("Utility", "Quality of life", 0xFF2ED47A),
    VISUALS("Visuals", "Graphics and performance", 0xFF9B7BFF),
    TRAILS("Trails", "Movement effects and styles", 0xFFFF72C8),
    PLAYER_FX("Player FX", "Cosmetic player effects", 0xFF70D9E8),
    SKY("Sky", "World sky and menu background", 0xFF5CD6FF),
    PACKS("Packs", "Turn resource packs on and off", 0xFFFF8A65),
    STYLE("Style", "Colours and HUD look", 0xFFC792EA),
    PROFILES("Profiles", "Save and switch setups", 0xFFB68CFF);

    public final String title, subtitle;
    public final int color;

    Section(String title, String subtitle, int color) {
        this.title = title; this.subtitle = subtitle; this.color = color;
    }

    /** Pages that list modules as tiles (the rest are settings pages). */
    public boolean hasModules() { return ordinal() <= UTILITY.ordinal(); }
}
