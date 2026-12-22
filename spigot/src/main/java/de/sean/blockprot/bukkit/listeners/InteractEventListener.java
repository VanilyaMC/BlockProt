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

package de.sean.blockprot.bukkit.listeners;

import de.sean.blockprot.bukkit.*;
import de.sean.blockprot.bukkit.events.BlockAccessEvent;
import de.sean.blockprot.bukkit.nbt.BlockNBTHandler;
import de.sean.blockprot.bukkit.nbt.PlayerSettingsHandler;
import de.sean.blockprot.bukkit.util.Refusals;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.type.Lectern;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InteractEventListener implements Listener {
    /**
     * Spawners are handled earlier than everything else. The spawner plugin opens its own menu on a
     * right click as soon as nobody has cancelled the event, so the lock must speak first.
     */
    @EventHandler(priority = EventPriority.LOW)
    public void spawnerInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null || event.getClickedBlock().getType() != Material.SPAWNER) return;
        handle(event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void playerInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() == null || event.getClickedBlock().getType() == Material.SPAWNER) return;
        handle(event);
    }

    private void handle(PlayerInteractEvent event) {
        // The InsaneShops plugin uses this weird FakeEvent event that inherits from PlayerInteractEvent.
        // We don't want to trigger on that interact event, so here's this check.
        if (event.getClass().getName().equals("Lme.TechsCode.InsaneShops.utilities.FakeEvent;"))
            return;

        if (event.getClickedBlock() == null) return;
        if (event.getHand() != EquipmentSlot.HAND) return; // The off hand fires the event a second time.
        if (BlockProt.getDefaultConfig().isWorldExcluded(event.getClickedBlock().getWorld())) return;
        if (!BlockProt.getDefaultConfig().isLockable(event.getClickedBlock().getType())) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        if (!player.isSneaking()) {
            BlockAccessEvent accessEvent = new BlockAccessEvent(event.getClickedBlock(), player);
            Bukkit.getPluginManager().callEvent(accessEvent);
            if (accessEvent.isCancelled()) {
                event.setCancelled(true);
                refuse(player, event);
            } else {
                BlockNBTHandler handler = BlockNBTHandler.view(event.getClickedBlock());
                if (!(accessEvent.shouldBypassProtections()
                    || handler.canAccess(player.getUniqueId().toString())
                    || player.hasPermission(Permissions.BYPASS.key()))) {
                    event.setCancelled(true);
                    refuse(player, event);
                } else if (event.getClickedBlock().getType() == Material.LECTERN && !handler.isOwner(player.getUniqueId())
                    && !accessEvent.shouldBypassProtections()) {
                    // With Lecterns you place the books by interacting with the block. canAccess will return true because the
                    // player has the READ permission, but this should not be allowed in this case. In the case that the player
                    // wants to take the book from the lectern (hasBook returns true) we already listen for PlayerTakeLecternBookEvent.
                    final var lectern = (Lectern)event.getClickedBlock().getBlockData();
                    if (!lectern.hasBook()) {
                        final var friend = handler.getFriend(player.getUniqueId().toString());
                        if (friend.isEmpty() || !friend.get().canWrite()) {
                            // The player cannot write and therefore is not allowed to place books into the Lectern.
                            event.setCancelled(true);
                            sendMessage(player, Translator.get(TranslationKey.MESSAGES__NO_PERMISSION));
                        }
                    }
                } else if (!(new PlayerSettingsHandler(player).hasPlayerInteractedWithMenu())) {
                    Long timestamp = LockHintMessageCooldown.getTimestamp(player);
                    if (timestamp == null || timestamp < System.currentTimeMillis() - (BlockProt.getDefaultConfig().getLockHintCooldown() * 1000)) {
                        // If they can access the block we'll notify them that they could
                        // potentially lock their blocks.
                        String message = Translator.get(TranslationKey.MESSAGES__LOCK_HINT);
                        if (!message.isEmpty()) {
                            LockHintMessageCooldown.setTimestamp(player);
                            var tooltip = Translator.get(TranslationKey.MESSAGES__HINT_HOVER_TEXT);
                            Messages.clickable(player, message, "/blockprot disablehints", tooltip);
                        }
                    }
                }
            }
        } else {
            if (event.hasItem()) return; // Only enter the menu with an empty hand.
            event.setCancelled(true);

            if (!player.hasPermission(Permissions.LOCK.key())) {
                sendMessage(player, Translator.get(TranslationKey.MESSAGES__NO_PERMISSION));
                return;
            }

            Inventory inv = BlockProtAPI.getInstance().getLockInventoryForBlock(event.getClickedBlock(), player);
            if (inv == null) {
                refuse(player, event);
            } else {
                new PlayerSettingsHandler(player).setHasPlayerInteractedWithMenu(true);
                player.openInventory(inv);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        LockHintMessageCooldown.remove(event.getPlayer());
    }

    private void refuse(@NotNull Player player, @NotNull PlayerInteractEvent event) {
        Refusals.send(player, event.getClickedBlock(), TranslationKey.MESSAGES__NO_PERMISSION);
    }

    private void sendMessage(@NotNull Player player, @NotNull String message) {
        Messages.actionBar(player, message);
    }

    private static class LockHintMessageCooldown {
        private static final ConcurrentHashMap<UUID, Long> timestamps = new ConcurrentHashMap<>();

        public static void setTimestamp(final @NotNull Player player) {
            timestamps.put(player.getUniqueId(), System.currentTimeMillis());
        }

        public static Long getTimestamp(final @NotNull Player player) {
            return timestamps.get(player.getUniqueId());
        }

        public static void remove(final @NotNull Player player) {
            timestamps.remove(player.getUniqueId());
        }
    }
}
