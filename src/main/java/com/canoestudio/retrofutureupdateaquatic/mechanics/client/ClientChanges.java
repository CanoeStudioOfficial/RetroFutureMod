package com.canoestudio.retrofutureupdateaquatic.mechanics.client;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import com.google.common.collect.ComparisonChain;
import com.google.common.collect.Ordering;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.world.GameType;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Mouse;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Comparator;

/**
 * Two of 1.13's small client changes:
 *
 * <ul>
 *   <li>the player list (Tab) sorts names ignoring case (18w06a; 1.14.4's {@code PlayerTabOverlayGui.PlayerComparator}
 *       compares names with {@code compareToIgnoreCase}): spectators last, then by team, then by name;</li>
 *   <li>clicking an item in the Creative inventory's item grid selects the search text, which shows it grayed and lets
 *       the next typing replace it (17w50a; 1.14.4's {@code CreativeScreen.handleMouseClick}).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID, value = Side.CLIENT)
public final class ClientChanges {

    private static Field searchField;
    private static InventoryBasic creativeGrid;

    private ClientChanges() {
    }

    /** 1.13's player list order; 1.12.2's when the setting is off. */
    public static final Comparator<NetworkPlayerInfo> PLAYER_ORDER = (a, b) -> {
        ScorePlayerTeam ta = a.getPlayerTeam();
        ScorePlayerTeam tb = b.getPlayerTeam();
        ComparisonChain chain = ComparisonChain.start()
                .compareTrueFirst(a.getGameType() != GameType.SPECTATOR, b.getGameType() != GameType.SPECTATOR)
                .compare(ta != null ? ta.getName() : "", tb != null ? tb.getName() : "");
        return ModConfig.mechanics.playerListOrder
                ? chain.compare(a.getGameProfile().getName(), b.getGameProfile().getName(), String::compareToIgnoreCase).result()
                : chain.compare(a.getGameProfile().getName(), b.getGameProfile().getName()).result();
    };

    /** Client pre-init: the player list's ordering (a static final field) becomes {@link #PLAYER_ORDER}. */
    public static void init() {
        try {
            for (Field f : GuiPlayerTabOverlay.class.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) && Ordering.class.isAssignableFrom(f.getType())) {
                    EnumHelper.setFailsafeFieldValue(f, null, Ordering.from(PLAYER_ORDER));
                    return;
                }
            }
            RetroFutureUpdateAquatic.LOGGER.warn("No player list ordering found; the player list sorts as 1.12.2's");
        } catch (Exception e) {
            RetroFutureUpdateAquatic.LOGGER.warn("Could not set the player list's order; it sorts as 1.12.2's", e);
        }
    }

    @SubscribeEvent
    public static void creativeClick(GuiScreenEvent.MouseInputEvent.Pre event) {
        if (!ModConfig.mechanics.creativeSearchSelect || !(event.getGui() instanceof GuiContainerCreative) || !Mouse.getEventButtonState()) {
            return;
        }
        GuiContainerCreative gui = (GuiContainerCreative) event.getGui();
        Slot slot = gui.getSlotUnderMouse();
        try {
            if (searchField == null) {
                for (Field f : GuiContainerCreative.class.getDeclaredFields()) {
                    if (f.getType() == GuiTextField.class) {
                        f.setAccessible(true);
                        searchField = f;
                    } else if (f.getType() == InventoryBasic.class && Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        creativeGrid = (InventoryBasic) f.get(null);
                    }
                }
            }
            if (slot != null && creativeGrid != null && slot.inventory == creativeGrid && searchField != null) {
                GuiTextField field = (GuiTextField) searchField.get(gui);
                if (field != null) {
                    field.setCursorPositionEnd();
                    field.setSelectionPos(0);
                }
            }
        } catch (IllegalAccessException e) {
            searchField = null;
        }
    }
}
