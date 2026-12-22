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

import java.util.List;

/** The lanterns that can be locked. Sea lanterns and jack o'lanterns are full blocks, not lanterns. */
public final class Lanterns {
    /** Material names; a server that does not know one of them skips it. */
    public static final List<String> NAMES = List.of(
        "LANTERN", "SOUL_LANTERN",
        "COPPER_LANTERN", "EXPOSED_COPPER_LANTERN", "WEATHERED_COPPER_LANTERN", "OXIDIZED_COPPER_LANTERN",
        "WAXED_COPPER_LANTERN", "WAXED_EXPOSED_COPPER_LANTERN", "WAXED_WEATHERED_COPPER_LANTERN",
        "WAXED_OXIDIZED_COPPER_LANTERN");

    private Lanterns() {
    }
}
