package dev.astra.nothingaccenticons;

final class LockscreenClockStateTest {
    private static class NativeClock {
        private boolean isDoze, isScreenOff;
        private Boolean isRegionDark;
    }
    private static final class Style extends NativeClock { }
    public static void main(String[] args) throws Exception {
        Style view = new Style();
        LockscreenClockState state = new LockscreenClockState(NativeClock.class);
        if (state.inactive(view) || state.darkText(view)) throw new AssertionError("Native null region follows white");
        ((NativeClock) view).isRegionDark = false;
        if (!state.darkText(view)) throw new AssertionError("Bright region uses dark glyphs");
        ((NativeClock) view).isDoze = true;
        if (!state.inactive(view)) throw new AssertionError("Doze left native");
        ((NativeClock) view).isDoze = false;
        ((NativeClock) view).isScreenOff = true;
        if (!state.inactive(view)) throw new AssertionError("Screen-off left native");
        System.out.println("LockscreenClockState: private base fields and subclass instances passed");
    }
}
