package net.goui.cosmicdungeon.client;

import java.util.*;

/** Plan a repair without touching Options or changing any non-preset action. */
final class SpawnerKeyConflicts {
    private SpawnerKeyConflicts() {}

    static BitSet resets(List<String> assigned, List<String> defaults, Set<String> other, int changed) {
        var keys = new ArrayList<>(assigned);
        var reset = new BitSet(keys.size());
        if (changed >= 0) {
            String key = keys.get(changed);
            if (!key.isEmpty() && (Collections.frequency(keys, key) > 1
                    || (other.contains(key) && !key.equals(defaults.get(changed))))) {
                keys.set(changed, defaults.get(changed));
                reset.set(changed);
            }
        }
        // Restore both ends of a collision, including a chain created by restoring a default.
        // Every pass fixes at least one more entry. The five built-in defaults are distinct.
        for (int pass = 0; pass < keys.size(); pass++) {
            var collisions = new BitSet(keys.size());
            for (int i = 0; i < keys.size(); i++)
                if (!keys.get(i).isEmpty() && Collections.frequency(keys, keys.get(i)) > 1) collisions.set(i);
            if (collisions.isEmpty()) break;
            collisions.stream().forEach(i -> keys.set(i, defaults.get(i)));
            reset.or(collisions);
        }
        return reset;
    }
}
