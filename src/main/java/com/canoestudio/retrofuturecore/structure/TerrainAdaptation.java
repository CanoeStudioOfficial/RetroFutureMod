package com.canoestudio.retrofuturecore.structure;

import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureStart;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class TerrainAdaptation {

    public enum Kind {
        NONE, BURY, BEARD_THIN, BEARD_BOX, ENCAPSULATE,
        PLATEAU
    }

    @FunctionalInterface
    public interface Planner {
        void startsNear(World world, int chunkX, int chunkZ, Consumer<StructureStart> out);
    }

    public interface AdaptingPiece {
        boolean rigid();

        int groundLevelDelta();

        int[] junctions();
    }

    public interface PlateauPiece {
        int groundY();

        int margin();

        int depth();
    }

    public static final class Entry {
        public final String kind;
        public final Kind adaptation;
        public final Planner planner;

        Entry(String kind, Kind adaptation, Planner planner) {
            this.kind = kind;
            this.adaptation = adaptation;
            this.planner = planner;
        }
    }

    private static final List<Entry> ENTRIES = new ArrayList<Entry>();

    private TerrainAdaptation() {
    }

    public static synchronized void register(String kind, Kind adaptation, Planner planner) {
        for (int i = 0; i < ENTRIES.size(); i++) {
            if (ENTRIES.get(i).kind.equals(kind)) {
                ENTRIES.set(i, new Entry(kind, adaptation, planner));
                return;
            }
        }
        ENTRIES.add(new Entry(kind, adaptation, planner));
    }

    public static synchronized List<Entry> registered() {
        return new ArrayList<Entry>(ENTRIES);
    }
}
