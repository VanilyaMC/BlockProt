/*
 * Copyright (C) 2021 - 2025 spnda
 * This file is part of BlockProt <https://github.com/spnda/BlockProt>.
 *
 * BlockProt is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * BlockProt is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with BlockProt.  If not, see <http://www.gnu.org/licenses/>.
 */

package de.sean.blockprot.bukkit.util;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Names of players who are not online. The lookup reads the player's data file, so it never runs
 * on the calling thread.
 */
public final class NameCache {
    private final Function<UUID, String> lookup;
    private final Executor async;
    private final ConcurrentHashMap<UUID, String> names = new ConcurrentHashMap<>();

    public NameCache(@NotNull final Function<UUID, String> lookup, @NotNull final Executor async) {
        this.lookup = lookup;
        this.async = async;
    }

    /** The name if it is known already, else null. */
    public @Nullable String cached(@NotNull final UUID id) {
        return names.get(id);
    }

    /** Looks the name up off the calling thread; {@code then} gets null for a player without a name. */
    public void load(@NotNull final UUID id, @NotNull final Consumer<String> then) {
        async.execute(() -> {
            final String name = lookup.apply(id);
            if (name != null) names.put(id, name);
            then.accept(name);
        });
    }

    public void forget(@NotNull final UUID id) {
        names.remove(id);
    }
}
