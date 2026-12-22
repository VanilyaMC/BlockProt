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


package de.sean.blockprot.cleanup;

/**
 * The decisions about who may lose a lock, kept free of any server class so they can be tested.
 *
 * <p>The rule behind all of them: a lock never opens because somebody else changed the land.
 * Claiming, buying, evicting or changing plot permissions leave locks alone. A town only has a say
 * over the locks of its own people ({@link #townHasSay}): a lock that was on a block before the town
 * claimed it stays, whatever the town does with the land afterwards. Locks of residents go when the
 * town clears its own plot, or the land leaves the town (unclaim, delete, ruin), or after the owner
 * left the town, when the grace period is over or the mayor removes them by hand. Every lock runs
 * out when its owner has been away for a long time.
 */
public final class LockRules {
    private static final long DAY_MILLIS = 86_400_000L;

    private LockRules() {
    }

    /**
     * Whether block physics of a locked block of this type is cancelled. Only falling anvils: the
     * server runs the event on the block that just changed, and cancelling it also stops the update
     * of its neighbours, so a locked door would open only one of its two halves. A door that loses
     * its support is kept by the block destroy event instead.
     */
    public static boolean holdsPhysics(final String typeName) {
        return typeName.endsWith("ANVIL");
    }

    /**
     * Whether lock data found where a chunk-stored lockable block was just placed is left over from
     * an earlier block: whatever stood there before was not lockable (air, water, a plant).
     */
    public static boolean leftoverOnPlace(final boolean placedKeepsLockInChunk, final boolean replacedIsLockable) {
        return placedKeepsLockInChunk && !replacedIsLockable;
    }

    /**
     * Whether a lock whose owner left the town has run out.
     *
     * @param orphanedAt When the owner left the town (epoch millis), 0 if he did not.
     * @param graceDays  Days the lock stays after that; 0 or less means it never runs out by this rule.
     */
    public static boolean orphanGraceOver(final long orphanedAt, final long now, final int graceDays) {
        if (orphanedAt <= 0 || graceDays <= 0) return false;
        return now - orphanedAt > graceDays * DAY_MILLIS;
    }

    /**
     * Whether the town of a block has any say over a lock on it: its owner is a resident, or was one
     * and left (the lock is marked then). Anybody else locked the block before the town claimed it;
     * claiming, unclaiming or ruining land over somebody's base must not open his chests.
     *
     * @param ownerIsResident The player who locked the block is a resident of that town.
     * @param orphanedAt      When the lock was marked as left behind (epoch millis), 0 if it was not.
     */
    public static boolean townHasSay(final boolean ownerIsResident, final long orphanedAt) {
        return ownerIsResident || orphanedAt > 0;
    }

    /**
     * Whether a mayor or assistant may take this lock off. A town authority never touches the lock
     * of a resident on that resident's own plot, nor the lock of a stranger.
     *
     * @param isTownAuthority         The player is the mayor or has an authority rank in the town of the block.
     * @param plotIsTownOwned         The plot has no resident owner (and the town may unlock such plots).
     * @param ownerIsResident         The player who locked the block is a resident of that town.
     * @param orphanedAt              When the lock was marked as left behind (epoch millis), 0 if it was not.
     * @param mayUnlockExResidentLock The town may take off the locks of somebody who left.
     */
    public static boolean townAuthorityMayUnlock(final boolean isTownAuthority, final boolean plotIsTownOwned,
                                                 final boolean ownerIsResident, final long orphanedAt,
                                                 final boolean mayUnlockExResidentLock) {
        if (!isTownAuthority || !townHasSay(ownerIsResident, orphanedAt)) return false;
        // Town land: the town decides. A lock of somebody who left: nobody is there to look after it.
        return plotIsTownOwned || (!ownerIsResident && mayUnlockExResidentLock);
    }
}
