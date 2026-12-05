package dev.astra.nothingaccenticons;

/** Remember startup state so a completed apply is never replayed after restarting. */
final class ApplyToken {
    private final String startup;
    private boolean pending;
    ApplyToken(String startup) { this.startup = startup; }
    synchronized boolean accept(String incoming) {
        if (pending || incoming == null || incoming.isEmpty() || incoming.equals(startup)) return false;
        pending = true;
        return true;
    }
}
