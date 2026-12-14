package com.canoestudio.retrofuturecore.freeze;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.util.math.MathHelper;

public final class FrozenHearts {

    public static final int FULL_U = 178;
    public static final int HALF_U = 187;
    private static final int MARGIN = 16;

    private FrozenHearts() {
    }

    public static boolean frozen(EntityLivingBase player) {
        return FreezeTicks.fullyFrozen(player) && !player.isPotionActive(MobEffects.POISON)
                && !player.isPotionActive(MobEffects.WITHER);
    }

    public static boolean shown() {
        return Presentation.isAtLeast(LookArea.TEXTURES, "1.17");
    }

    public static List<int[]> draws(int health, int healthLast, boolean highlight, float healthMax, float absorb,
                                    int updateCounter, boolean regenActive, int left, int top) {
        List<int[]> out = new ArrayList<int[]>();
        int healthRows = MathHelper.ceil((healthMax + absorb) / 2.0F / 10.0F);
        int rowHeight = Math.max(10 - (healthRows - 2), 3);
        Random rand = new Random((long) (updateCounter * 312871));
        int regen = regenActive ? updateCounter % 25 : -1;
        float absorbRemaining = absorb;
        for (int i = MathHelper.ceil((healthMax + absorb) / 2.0F) - 1; i >= 0; --i) {
            int row = MathHelper.ceil((float) (i + 1) / 10.0F) - 1;
            int x = left + i % 10 * 8;
            int y = top - row * rowHeight;
            if (health <= 4) {
                y += rand.nextInt(2);
            }
            if (i == regen) {
                y -= 2;
            }
            boolean over = false;
            if (highlight) {
                if (i * 2 + 1 < healthLast) {
                    out.add(new int[] {x, y, FULL_U});
                    over = true;
                } else if (i * 2 + 1 == healthLast) {
                    out.add(new int[] {x, y, HALF_U});
                    over = true;
                }
            }
            if (absorbRemaining > 0.0F) {
                int u;
                if (absorbRemaining == absorb && absorb % 2.0F == 1.0F) {
                    u = MARGIN + 153;
                    absorbRemaining -= 1.0F;
                } else {
                    u = MARGIN + 144;
                    absorbRemaining -= 2.0F;
                }
                if (over) {
                    out.add(new int[] {x, y, u});
                }
            } else if (i * 2 + 1 < health) {
                out.add(new int[] {x, y, FULL_U});
            } else if (i * 2 + 1 == health) {
                out.add(new int[] {x, y, HALF_U});
            }
        }
        return out;
    }
}
