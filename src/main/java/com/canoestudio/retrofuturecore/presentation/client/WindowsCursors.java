package com.canoestudio.retrofuturecore.presentation.client;

import com.sun.jna.Function;
import com.sun.jna.Native;
import com.sun.jna.Pointer;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class WindowsCursors {

    private static Function loadCursor;

    private WindowsCursors() {
    }

    static long load(int id) {
        if (loadCursor == null) {
            loadCursor = Function.getFunction("user32", "LoadCursorW");
        }
        Pointer p = (Pointer) loadCursor.invoke(Pointer.class, new Object[] {Pointer.NULL, Pointer.createConstant(id)});
        return p == null ? 0L : Pointer.nativeValue(p);
    }

    static int pointerSize() {
        return Native.POINTER_SIZE;
    }
}
