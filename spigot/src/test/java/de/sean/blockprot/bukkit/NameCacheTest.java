package de.sean.blockprot.bukkit;

import de.sean.blockprot.bukkit.util.NameCache;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class NameCacheTest {
    private final List<Runnable> queued = new ArrayList<>();
    private final List<String> got = new ArrayList<>();
    private int lookups;

    @Test
    void theLookupNeverRunsOnTheCallingThreadAndRunsOncePerName() {
        var id = UUID.randomUUID();
        var cache = new NameCache(u -> {
            lookups++;
            return ".Bedrock";
        }, queued::add);

        assertNull(cache.cached(id));
        cache.load(id, got::add);
        assertEquals(0, lookups);
        queued.remove(0).run();
        assertEquals(List.of(".Bedrock"), got);
        assertEquals(".Bedrock", cache.cached(id));
        assertEquals(1, lookups);

        cache.forget(id);
        assertNull(cache.cached(id));
    }

    @Test
    void anUnknownPlayerIsNotCached() {
        var id = UUID.randomUUID();
        var cache = new NameCache(u -> null, queued::add);
        cache.load(id, got::add);
        queued.remove(0).run();
        assertEquals(1, got.size());
        assertNull(got.get(0));
        assertNull(cache.cached(id));
    }
}
