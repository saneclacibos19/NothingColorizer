package dev.astra.nothingaccenticons;

import java.util.ArrayList;
import java.util.List;

final class PaletteSourceTest {
    public static void main(String[] args) {
        PaletteSource single = new PaletteSource(List.of(0xff0077ff));
        check(!single.isTriple() && single.colors().size() == 1, "Single is a source, not three identical accents");
        ArrayList<Integer> input = new ArrayList<>(List.of(0xff000000, 0xffffffff, 0xffff0000));
        PaletteSource triple = new PaletteSource(input);
        input.set(0, 0xff00ff00);
        check(triple.colors().get(0) == 0xff000000, "Draft does not retain caller's mutable list");
        for (int index = 0; index < 3; index++) {
            PaletteSource edited = triple.withColor(index, 0xff0077ff);
            for (int other = 0; other < 3; other++) {
                check(edited.colors().get(other).equals(index == other ? 0xff0077ff : triple.colors().get(other)),
                        "Editing one accent preserves the others");
            }
            check(triple.colors().equals(List.of(0xff000000, 0xffffffff, 0xffff0000)), "Original survives cancel");
        }
        check(single.equals(new PaletteSource(List.of(0xff0077ff))), "Value equality for no-op detection");
        check(single.hashCode() == new PaletteSource(List.of(0xff0077ff)).hashCode(), "Stable value hash");
        check(!single.equals(new PaletteSource(List.of(0xff0077ff, 0xff0077ff, 0xff0077ff))), "Source kinds stay distinct");
        rejects(() -> new PaletteSource(List.of()));
        rejects(() -> new PaletteSource(List.of(0xff000000, 0xffffffff)));
        rejects(() -> new PaletteSource(List.of(0xff000000, 0xffffffff, 0xffff0000, 0xff00ff00)));
        rejects(() -> new PaletteSource(List.of(0x800077ff)));
        rejects(() -> new PaletteSource(null));
        rejects(() -> new PaletteSource(java.util.Arrays.asList((Integer) null)));
        rejects(() -> single.withColor(1, 0xff000000));
        rejects(() -> triple.withColor(-1, 0xff000000));
        try { triple.colors().set(0, 0xff0077ff); throw new AssertionError("Mutable snapshot"); }
        catch (UnsupportedOperationException expected) { }
        System.out.println("PaletteSource: immutable single/triple, independent edits, cancel and validation passed");
    }

    private static void rejects(Runnable action) {
        try { action.run(); throw new AssertionError("Invalid source accepted"); }
        catch (IllegalArgumentException | NullPointerException | IndexOutOfBoundsException expected) { }
    }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
