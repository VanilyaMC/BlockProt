package de.sean.blockprot.cleanup;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LockRulesTest {
    private static final long DAY = 86_400_000L;

    @Test
    void aLockOfSomebodyWhoNeverLeftNeverRunsOut() {
        assertFalse(LockRules.orphanGraceOver(0, 100 * DAY, 7));
    }

    @Test
    void aLockStaysDuringTheGracePeriod() {
        assertFalse(LockRules.orphanGraceOver(10 * DAY, 16 * DAY, 7));
        assertFalse(LockRules.orphanGraceOver(10 * DAY, 17 * DAY, 7));
    }

    @Test
    void aLockRunsOutAfterTheGracePeriod() {
        assertTrue(LockRules.orphanGraceOver(10 * DAY, 17 * DAY + 1, 7));
    }

    @Test
    void zeroGraceDaysTurnsTheRuleOff() {
        assertFalse(LockRules.orphanGraceOver(10 * DAY, 500 * DAY, 0));
    }

    @Test
    void aTownAuthorityUnlocksOnTownPlots() {
        assertTrue(LockRules.townAuthorityMayUnlock(true, true, true));
    }

    @Test
    void aTownAuthorityNeverUnlocksAResidentsLockOnThatResidentsPlot() {
        assertFalse(LockRules.townAuthorityMayUnlock(true, false, true));
    }

    @Test
    void aTownAuthorityUnlocksTheLockOfSomebodyWhoLeft() {
        assertTrue(LockRules.townAuthorityMayUnlock(true, false, false));
    }

    @Test
    void anOrdinaryResidentNeverUnlocksAnything() {
        assertFalse(LockRules.townAuthorityMayUnlock(false, true, false));
        assertFalse(LockRules.townAuthorityMayUnlock(false, false, false));
    }

    @Test
    void onlyAnvilsHoldPhysics() {
        assertTrue(LockRules.holdsPhysics("ANVIL"));
        assertTrue(LockRules.holdsPhysics("DAMAGED_ANVIL"));
        for (final String type : new String[]{"OAK_DOOR", "IRON_DOOR", "COPPER_DOOR", "OAK_TRAPDOOR", "OAK_FENCE_GATE", "LANTERN"}) {
            assertFalse(LockRules.holdsPhysics(type), type);
        }
    }

    @Test
    void lockDataIsLeftoverOnlyWhereNoLockableBlockStoodBefore() {
        assertTrue(LockRules.leftoverOnPlace(true, false));
        assertFalse(LockRules.leftoverOnPlace(true, true));
        assertFalse(LockRules.leftoverOnPlace(false, false));
    }
}
