/*
 *  Copyright (C) <2024> <XiaoMoMi>
 *
 *  This program is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package net.momirealms.customnameplates.bukkit.util;

import it.unimi.dsi.fastutil.ints.IntList;

/** Standalone smoke test. No running server required. */
public final class RemovalIdsTest {
    public static final class Lazy {
        public int single = 73;
        private volatile IntList ids;
        public IntList getEntityIds() {
            if (ids == null) ids = IntList.of(single);
            return ids;
        }
    }
    public record Mapped(int header, IntList a) {}
    public static final class Legacy {
        public static final IntList EMPTY = IntList.of();
        private int header = -1;
        private final IntList ids = IntList.of(2, 4, 7);
    }
    public static void main(String[] args) throws ReflectiveOperationException {
        RemovalIds lazy = RemovalIds.bind(Lazy.class);
        Lazy one = new Lazy();
        verify(lazy.read(one), IntList.of(73));
        verify(lazy.read(one), IntList.of(73));
        one.ids = IntList.of(0, 101, 102);
        verify(lazy.read(one), one.ids);
        RemovalIds mapped = RemovalIds.bind(Mapped.class);
        verify(mapped.read(new Mapped(1, IntList.of())), IntList.of());
        verify(RemovalIds.bind(Legacy.class).read(new Legacy()), IntList.of(2, 4, 7));
        try {
            RemovalIds.bind(Integer.class);
            throw new AssertionError("Accepted incompatible packet");
        } catch (IllegalStateException expected) { /* unsupported layout */ }
        System.out.println("PASS lazy single / repeated / batch / empty / mapped / field / incompatible");
    }

    private static void verify(IntList actual, IntList expected) {
        if (!expected.equals(actual)) throw new AssertionError(actual);
    }
}
