package com.canoestudio.retrofutureupdateaquatic.fish;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;

final class SwitchTables {

    private SwitchTables() {
    }

    static void grow(Class<? extends Enum<?>> type, String holder) {
        int values = type.getEnumConstants().length;
        try {
            Class<?> c = Class.forName(holder, true, SwitchTables.class.getClassLoader());
            for (Field f : c.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers()) || f.getType() != int[].class) {
                    continue;
                }
                f.setAccessible(true);
                int[] table = (int[]) f.get(null);
                if (table == null || table.length >= values) {
                    continue;
                }
                Field theUnsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
                theUnsafe.setAccessible(true);
                sun.misc.Unsafe unsafe = (sun.misc.Unsafe) theUnsafe.get(null);
                unsafe.putObjectVolatile(unsafe.staticFieldBase(f), unsafe.staticFieldOffset(f), Arrays.copyOf(table, values));
                RetroFutureUpdateAquatic.LOGGER.info("Lengthened {}'s {} table from {} to {} entries.", holder,
                        type.getSimpleName(), table.length, values);
            }
        } catch (Throwable t) {
            // No such class in this build of the game, or a JVM that will not hand out the field: the early add
            // is what matters, and it has happened.
            RetroFutureUpdateAquatic.LOGGER.debug("Could not check {}: {}", holder, t.toString());
        }
    }
}
