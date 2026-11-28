package net.goui.cosmicdungeon.client.video;

import net.neoforged.bus.api.Event;
import java.util.Objects;
import java.util.function.Supplier;

/** Fired on the client game bus only after a confirmed personal quest acceptance. */
public final class OpenIntroEvent extends Event {
    private Supplier<IntroPlayback> factory;

    public void player(Supplier<IntroPlayback> factory) {
        this.factory = Objects.requireNonNull(factory);
    }

    IntroPlayback open() {
        if (factory == null) throw new IllegalStateException("CosmicVideos did not register a player");
        return Objects.requireNonNull(factory.get());
    }
}
