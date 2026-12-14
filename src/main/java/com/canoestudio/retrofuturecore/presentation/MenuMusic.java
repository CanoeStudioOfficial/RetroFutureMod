package com.canoestudio.retrofuturecore.presentation;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class MenuMusic {

    private MenuMusic() {
    }

    public static final class Track {
        public final String soundName;
        public final int weight;
        public final float volume;

        public Track(String soundName, int weight) {
            this(soundName, weight, 1.0F);
        }

        public Track(String soundName, int weight, float volume) {
            this.soundName = soundName;
            this.weight = weight;
            this.volume = volume;
        }

        @Override
        public String toString() {
            return this.soundName + "x" + this.weight;
        }
    }

    public static boolean changed(List<Contribution> installed) {
        for (Contribution c : installed) {
            if (!c.musicAdds.isEmpty() || !c.musicRemoves.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public static List<Track> pool(List<Track> base, List<Contribution> installed) {
        List<Track> pool = new ArrayList<Track>(base);
        for (Contribution c : installed) {
            for (String removed : c.musicRemoves) {
                pool.removeIf(t -> matches(t.soundName, removed));
            }
            for (Contribution.MenuTrack added : c.musicAdds) {
                pool.removeIf(t -> t.soundName.equals(added.soundName));
                pool.add(new Track(added.soundName, added.weight, added.volume));
            }
        }
        return pool;
    }

    static boolean matches(String soundName, String removed) {
        if (removed.indexOf(':') >= 0) {
            return soundName.equals(removed);
        }
        int colon = soundName.indexOf(':');
        return (colon >= 0 ? soundName.substring(colon + 1) : soundName).equals(removed);
    }

    public static int frequencyDelay(String frequency, int minDelay, int maxDelay, Random random) {
        if ("constant".equals(frequency)) {
            return 100;
        }
        int cap = ("frequent".equals(frequency) ? 10 : 20) * 1200;
        int lo = Math.min(minDelay, cap);
        int hi = Math.min(maxDelay, cap);
        return hi <= lo ? lo : lo + random.nextInt(hi - lo + 1);
    }

    public static Track pick(List<Track> pool, Random random) {
        int total = 0;
        for (Track t : pool) {
            total += t.weight;
        }
        if (total <= 0) {
            return null;
        }
        int r = random.nextInt(total);
        for (Track t : pool) {
            r -= t.weight;
            if (r < 0) {
                return t;
            }
        }
        return pool.get(pool.size() - 1);
    }
}
