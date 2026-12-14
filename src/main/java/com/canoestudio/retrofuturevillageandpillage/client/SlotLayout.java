package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

@SideOnly(Side.CLIENT)
public final class SlotLayout {

    private static final int[][] TRADE_SLOTS = {{136, 37}, {162, 37}, {220, 37}};

    private static final int INVENTORY_X = 108;
    private static final int INVENTORY_Y = 84;
    private static final int HOTBAR_Y = 142;
    private static final int SLOT_PITCH = 18;

    @Nullable
    private static Field xPos;

    @Nullable
    private static Field yPos;

    private static boolean resolved;
    private static boolean available;

    private SlotLayout() {
    }

    public static boolean isAvailable() {
        resolve();
        return available;
    }

    public static void apply(Container container) {
        if (!isAvailable()) {
            return;
        }

        for (int i = 0; i < container.inventorySlots.size(); i++) {
            Slot slot = container.inventorySlots.get(i);

            if (i < TRADE_SLOTS.length) {
                move(slot, TRADE_SLOTS[i][0], TRADE_SLOTS[i][1]);
            } else if (i < TRADE_SLOTS.length + 27) {
                int index = i - TRADE_SLOTS.length;
                move(slot, INVENTORY_X + (index % 9) * SLOT_PITCH, INVENTORY_Y + (index / 9) * SLOT_PITCH);
            } else if (i < TRADE_SLOTS.length + 36) {
                int index = i - TRADE_SLOTS.length - 27;
                move(slot, INVENTORY_X + index * SLOT_PITCH, HOTBAR_Y);
            }
        }
    }

    private static void move(Slot slot, int x, int y) {
        try {
            xPos.setInt(slot, x);
            yPos.setInt(slot, y);
        } catch (IllegalAccessException e) {
            // Reported once at resolve time; failing per-slot here would spam the log.
        }
    }

    private static void resolve() {
        if (resolved) {
            return;
        }
        resolved = true;

        try {
            xPos = unfinalise(ReflectionHelper.findField(Slot.class, "xPos", "field_75223_e"));
            yPos = unfinalise(ReflectionHelper.findField(Slot.class, "yPos", "field_75221_f"));
            available = true;
        } catch (Exception e) {
            RetroFutureVillageAndPillage.LOGGER.error(
                    "Could not make Slot positions writable; falling back to the vanilla trade "
                            + "screen. Trading itself is unaffected.", e);
            available = false;
        }
    }

    private static Field unfinalise(Field field) throws Exception {
        field.setAccessible(true);
        Field modifiers = Field.class.getDeclaredField("modifiers");
        modifiers.setAccessible(true);
        modifiers.setInt(field, field.getModifiers() & ~Modifier.FINAL);
        return field;
    }
}
