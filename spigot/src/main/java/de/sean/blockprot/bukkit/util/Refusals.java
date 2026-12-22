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

import de.sean.blockprot.bukkit.BlockProt;
import de.sean.blockprot.bukkit.Messages;
import de.sean.blockprot.bukkit.TranslationKey;
import de.sean.blockprot.bukkit.Translator;
import de.sean.blockprot.bukkit.nbt.BlockNBTHandler;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.function.BiConsumer;

/** The refusal a player reads on somebody else's lock: it names the owner. */
public final class Refusals {
    private static final NameCache NAMES = new NameCache(
        id -> Bukkit.getOfflinePlayer(id).getName(),
        task -> Bukkit.getAsyncScheduler().runNow(BlockProt.getInstance(), scheduled -> task.run()));

    private Refusals() {
    }

    /** Above the hotbar. {@code fallback} is used when nobody else's lock is the reason. */
    public static void send(@NotNull final Player player, @NotNull final Block block, @NotNull final TranslationKey fallback) {
        send(player, block, fallback, Messages::actionBar);
    }

    public static void send(@NotNull final Player player, @NotNull final Block block,
                            @NotNull final TranslationKey fallback, @NotNull final BiConsumer<Player, String> sender) {
        final UUID owner = otherOwner(player, block);
        if (owner == null) {
            sender.accept(player, Translator.get(fallback));
            return;
        }
        final Player online = Bukkit.getPlayer(owner);
        final String known = online != null ? online.getName() : NAMES.cached(owner);
        if (known != null) {
            sender.accept(player, lockedBy(known));
            return;
        }
        NAMES.load(owner, name -> player.getScheduler().run(BlockProt.getInstance(),
            task -> sender.accept(player, name == null ? Translator.get(fallback) : lockedBy(name)), null));
    }

    public static void forgetName(@NotNull final UUID id) {
        NAMES.forget(id);
    }

    private static @NotNull String lockedBy(@NotNull final String name) {
        return Translator.get(TranslationKey.MESSAGES__LOCKED_BY).replace("%owner%", name);
    }

    private static UUID otherOwner(@NotNull final Player player, @NotNull final Block block) {
        if (!BlockProt.getDefaultConfig().isLockable(block.getType())) return null;
        final BlockNBTHandler handler = BlockNBTHandler.view(block);
        if (!handler.isProtected() || handler.isOwner(player.getUniqueId())) return null;
        try {
            return UUID.fromString(handler.getOwner());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
