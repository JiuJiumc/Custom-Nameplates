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

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Bind once. Forks may store a single ID and lazily materialize the list in the getter. */
@FunctionalInterface
public interface RemovalIds {
    IntList read(Object packet) throws ReflectiveOperationException;

    static RemovalIds bind(Class<?> packetType) {
        Method getter = null;
        boolean ambiguous = false;
        for (Method method : packetType.getMethods()) {
            if (Modifier.isStatic(method.getModifiers()) || method.getParameterCount() != 0
                    || !IntList.class.isAssignableFrom(method.getReturnType()) || method.isBridge()) continue;
            if (method.getName().equals("getEntityIds")) return fromGetter(method);
            if (getter == null) getter = method;
            else ambiguous = true;
        }
        if (ambiguous) throw new IllegalStateException("Ambiguous remove packet getters in " + packetType);
        if (getter != null) return fromGetter(getter); // Obfuscated server mappings

        // Older field-only packets. An arbitrary int field is never a list of removed IDs.
        Field ids = null;
        for (Field field : packetType.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || !IntList.class.isAssignableFrom(field.getType())) continue;
            if (ids != null) throw new IllegalStateException("Ambiguous ID fields in " + packetType);
            ids = field;
        }
        if (ids == null || !ids.trySetAccessible()) throw new IllegalStateException("No readable IDs in " + packetType);
        Field field = ids;
        return packet -> requireIds(field.get(packet));
    }

    private static RemovalIds fromGetter(Method getter) {
        return packet -> requireIds(getter.invoke(packet));
    }

    private static IntList requireIds(Object value) throws ReflectiveOperationException {
        if (value instanceof IntList ids) return ids;
        throw new ReflectiveOperationException("Remove packet returned no entity IDs");
    }
}
