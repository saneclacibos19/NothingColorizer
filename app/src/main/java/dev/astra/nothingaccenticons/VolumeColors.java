package dev.astra.nothingaccenticons;

final class VolumeColors {
    private VolumeColors() {}

    static int rowIcon(int current, int inactive, int accent, boolean expanded, boolean active, boolean enabled) {
        if (current != inactive && current != accent && !WidgetTint.isLightNeutral(current)) return current;
        return !expanded || (active && enabled) ? WidgetTint.apply(current, accent) : inactive;
    }
}
