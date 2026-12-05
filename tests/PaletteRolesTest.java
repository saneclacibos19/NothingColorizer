package dev.astra.nothingaccenticons;

import java.util.EnumMap;
import java.util.Map;

final class PaletteRolesTest {
    public static void main(String[] args) {
        var light = values(0xff000000);
        var dark = values(0xffffffff);
        PaletteRoles roles = new PaletteRoles(light, dark);
        light.put(PaletteRoles.Role.PRIMARY, 0xffff0000);
        check(roles.color(PaletteRoles.Role.PRIMARY, false) == 0xff000000, "Light snapshot immutable");
        check(roles.color(PaletteRoles.Role.PRIMARY, true) == 0xffffffff, "Separate dark roles");
        check(roles.color(PaletteRoles.Role.ERROR, true) == 0xffffffff, "Error is a resolved role, not accent");
        var revised = values(0xff000000);
        revised.put(PaletteRoles.Role.TERTIARY, 0xff0077ff);
        var edited = new PaletteRoles(revised, dark);
        check(edited.color(PaletteRoles.Role.PRIMARY, false) == roles.color(PaletteRoles.Role.PRIMARY, false), "Independent primary");
        check(edited.color(PaletteRoles.Role.SECONDARY, false) == roles.color(PaletteRoles.Role.SECONDARY, false), "Independent secondary");
        check(edited.color(PaletteRoles.Role.TERTIARY, false) == 0xff0077ff, "Tertiary retained");
        check(edited.color(PaletteRoles.Role.TERTIARY, true) == 0xffffffff, "No cross-theme overwrite");
        check(roles.equals(new PaletteRoles(values(0xff000000), dark)), "Deterministic value equality");
        rejects(() -> new PaletteRoles(Map.of(), dark));
        revised.put(PaletteRoles.Role.PRIMARY, 0x80000000);
        rejects(() -> new PaletteRoles(revised, dark));
        try { roles.light().clear(); throw new AssertionError("Mutable roles"); }
        catch (UnsupportedOperationException expected) { }
        System.out.println("PaletteRoles: complete immutable light/dark snapshots, independent roles, validation passed");
    }
    private static EnumMap<PaletteRoles.Role, Integer> values(int color) {
        var result = new EnumMap<PaletteRoles.Role, Integer>(PaletteRoles.Role.class);
        for (var role : PaletteRoles.Role.values()) result.put(role, color);
        return result;
    }
    private static void rejects(Runnable action) {
        try { action.run(); throw new AssertionError("Invalid snapshot accepted"); }
        catch (IllegalArgumentException expected) { }
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
