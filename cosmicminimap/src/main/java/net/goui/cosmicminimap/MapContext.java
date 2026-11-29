package net.goui.cosmicminimap;

/** Run identity and physical/template dimension pair, always established by the server. */
public record MapContext(long runId, String dungeonId, String dimensionId, String templateDimensionId) {
    public MapContext {
        if (runId <= 0 || dungeonId.isBlank() || dimensionId.isBlank() || templateDimensionId.isBlank()) {
            throw new IllegalArgumentException("Incomplete dungeon map context");
        }
    }
}
