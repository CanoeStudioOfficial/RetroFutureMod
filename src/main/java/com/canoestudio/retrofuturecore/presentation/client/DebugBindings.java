package com.canoestudio.retrofuturecore.presentation.client;

import com.canoestudio.retrofuturecore.presentation.DebugKeys;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.VanillaRevisions;

import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class DebugBindings {

    public static final String CATEGORY = "key.category.minecraft.debug";
    public static final int OPTIONS = 64;

    static final Map<Integer, String> NAMES = new LinkedHashMap<Integer, String>();

    static {
        NAMES.put(Keyboard.KEY_A, "key.debug.reloadChunk");
        NAMES.put(Keyboard.KEY_B, "key.debug.showHitboxes");
        NAMES.put(Keyboard.KEY_D, "key.debug.clearChat");
        NAMES.put(Keyboard.KEY_G, "key.debug.showChunkBorders");
        NAMES.put(Keyboard.KEY_H, "key.debug.showAdvancedTooltips");
        NAMES.put(Keyboard.KEY_I, "key.debug.copyRecreateCommand");
        NAMES.put(Keyboard.KEY_N, "key.debug.spectate");
        NAMES.put(Keyboard.KEY_F4, "key.debug.switchGameMode");
        NAMES.put(Keyboard.KEY_F6, "key.debug.debugOptions");
        NAMES.put(Keyboard.KEY_P, "key.debug.focusPause");
        NAMES.put(Keyboard.KEY_S, "key.debug.dumpDynamicTextures");
        NAMES.put(Keyboard.KEY_T, "key.debug.reloadResourcePacks");
        NAMES.put(Keyboard.KEY_L, "key.debug.profiling");
        NAMES.put(Keyboard.KEY_C, "key.debug.copyLocation");
        NAMES.put(Keyboard.KEY_V, "key.debug.dumpVersion");
        NAMES.put(Keyboard.KEY_1, "key.debug.profilingChart");
        NAMES.put(Keyboard.KEY_2, "key.debug.fpsCharts");
        NAMES.put(Keyboard.KEY_3, "key.debug.networkCharts");
    }

    private static KeyBinding modifier;
    private static KeyBinding overlay;
    private static KeyBinding crash;
    private static final Map<Integer, KeyBinding> COMBOS = new LinkedHashMap<Integer, KeyBinding>();

    private DebugBindings() {
    }

    public static boolean active() {
        return modifier != null;
    }

    static void register() {
        if (!VanillaRevisions.debugKeyBinds(Presentation.newest(com.canoestudio.retrofuturecore.presentation.LookArea.DEBUG)) || modifier != null) {
            return;
        }
        overlay = bind("key.debug.overlay", Keyboard.KEY_F3);
        modifier = bind("key.debug.modifier", Keyboard.KEY_F3);
        crash = bind("key.debug.crash", Keyboard.KEY_C);
        for (Integer code : DebugKeys.map(Presentation.installed(com.canoestudio.retrofuturecore.presentation.LookArea.DEBUG)).keySet()) {
            String name = NAMES.get(code);
            if (name != null && !COMBOS.containsKey(code)) {
                COMBOS.put(code, bind(name, code));
            }
        }
    }

    private static KeyBinding bind(String name, int code) {
        KeyBinding k = new KeyBinding(name, DEBUG, code, CATEGORY);
        ClientRegistry.registerKeyBinding(k);
        return k;
    }

    public static List<KeyBinding> binds() {
        List<KeyBinding> out = new ArrayList<KeyBinding>();
        if (modifier != null) {
            Collections.addAll(out, overlay, modifier, crash);
            out.addAll(COMBOS.values());
        }
        return out;
    }

    static int modifierKey(int vanilla) {
        return modifier == null ? vanilla : modifier.getKeyCode();
    }

    static int overlayKey(int vanilla) {
        return overlay == null ? vanilla : overlay.getKeyCode();
    }

    static int crashKey(int vanilla) {
        return crash == null ? vanilla : crash.getKeyCode();
    }

    public static int translate(int pressed) {
        if (modifier == null) {
            return pressed;
        }
        for (Map.Entry<Integer, KeyBinding> e : COMBOS.entrySet()) {
            if (e.getValue().getKeyCode() == pressed) {
                return e.getKey();
            }
        }
        return COMBOS.containsKey(pressed) ? -1 : pressed;
    }

    static String comboName(int defaultCode) {
        int mod = modifierKey(Keyboard.KEY_F3);
        KeyBinding b = COMBOS.get(defaultCode);
        int key = b == null ? defaultCode : b.getKeyCode();
        return GameSettings.getKeyDisplayString(mod) + "+" + GameSettings.getKeyDisplayString(key);
    }

    static final IKeyConflictContext DEBUG = new IKeyConflictContext() {
        @Override
        public boolean isActive() {
            // Never active: Forge's KeyBindingMap hands a press to the first active bind on that key, so an active F3 + 2
            // bind on 2 took the press from Hotbar Slot 2 (and F3 + 1 from slot 1). The binds are only read for their key
            // codes (P7, P30), never for being pressed, so they lose nothing.
            return false;
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return false;
        }
    };
}
