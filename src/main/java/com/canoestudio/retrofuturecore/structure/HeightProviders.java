package com.canoestudio.retrofuturecore.structure;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class HeightProviders {

    private HeightProviders() {
    }

    public static final class Context {
        public final int minY;
        public final int height;
        public final int seaLevel;

        public Context(int minY, int height, int seaLevel) {
            this.minY = minY;
            this.height = height;
            this.seaLevel = seaLevel;
        }

        public int absolute(int y) {
            if (y >= this.minY || this.minY <= -64) {
                return y;
            }
            return this.minY + Math.floorDiv((y + 64) * this.height, 384);
        }
    }

    public abstract static class Anchor {
        public abstract int resolve(Context c);

        public static Anchor read(JsonElement json) {
            JsonObject o = json.getAsJsonObject();
            if (o.has("absolute")) {
                final int y = o.get("absolute").getAsInt();
                return new Anchor() {
                    @Override
                    public int resolve(Context c) {
                        return c.absolute(y);
                    }

                    @Override
                    public String toString() {
                        return y + " absolute";
                    }
                };
            }
            if (o.has("above_bottom")) {
                final int n = o.get("above_bottom").getAsInt();
                return new Anchor() {
                    @Override
                    public int resolve(Context c) {
                        return c.minY + n;
                    }

                    @Override
                    public String toString() {
                        return n + " above bottom";
                    }
                };
            }
            if (o.has("below_top")) {
                final int n = o.get("below_top").getAsInt();
                return new Anchor() {
                    @Override
                    public int resolve(Context c) {
                        return c.height - 1 + c.minY - n;
                    }

                    @Override
                    public String toString() {
                        return n + " below top";
                    }
                };
            }
            if (o.has("relative_to_sea_level")) {
                final int n = o.get("relative_to_sea_level").getAsInt();
                return new Anchor() {
                    @Override
                    public int resolve(Context c) {
                        return c.seaLevel + n;
                    }

                    @Override
                    public String toString() {
                        return n + " relative to sea level";
                    }
                };
            }
            throw new IllegalArgumentException("Not a vertical anchor: " + json);
        }

        static boolean is(JsonElement json) {
            if (!json.isJsonObject()) {
                return false;
            }
            JsonObject o = json.getAsJsonObject();
            return o.has("absolute") || o.has("above_bottom") || o.has("below_top") || o.has("relative_to_sea_level");
        }
    }

    public abstract static class Height {
        public abstract int sample(Random random, Context c);
    }

    public static Height read(JsonElement json) {
        if (Anchor.is(json)) {
            return constant(Anchor.read(json));
        }
        JsonObject o = json.getAsJsonObject();
        String type = ModernPalette.full(o.get("type").getAsString());
        switch (type) {
            case "minecraft:constant":
                return constant(Anchor.read(o.get("value")));
            case "minecraft:uniform": {
                final Anchor min = Anchor.read(o.get("min_inclusive"));
                final Anchor max = Anchor.read(o.get("max_inclusive"));
                return new Height() {
                    @Override
                    public int sample(Random random, Context c) {
                        int lo = min.resolve(c);
                        int hi = max.resolve(c);
                        if (lo > hi) {
                            warn(this, lo, hi);
                            return lo;
                        }
                        return betweenInclusive(random, lo, hi);
                    }

                    @Override
                    public String toString() {
                        return "uniform(" + min + ", " + max + ")";
                    }
                };
            }
            case "minecraft:biased_to_bottom": {
                final Anchor min = Anchor.read(o.get("min_inclusive"));
                final Anchor max = Anchor.read(o.get("max_inclusive"));
                final int inner = o.has("inner") ? o.get("inner").getAsInt() : 1;
                return new Height() {
                    @Override
                    public int sample(Random random, Context c) {
                        int lo = min.resolve(c);
                        int hi = max.resolve(c);
                        if (hi - lo - inner + 1 <= 0) {
                            warn(this, lo, hi);
                            return lo;
                        }
                        int limit = random.nextInt(hi - lo - inner + 1);
                        return random.nextInt(limit + inner) + lo;
                    }

                    @Override
                    public String toString() {
                        return "biased_to_bottom(" + min + ", " + max + ", " + inner + ")";
                    }
                };
            }
            case "minecraft:very_biased_to_bottom": {
                final Anchor min = Anchor.read(o.get("min_inclusive"));
                final Anchor max = Anchor.read(o.get("max_inclusive"));
                final int inner = o.has("inner") ? o.get("inner").getAsInt() : 1;
                return new Height() {
                    @Override
                    public int sample(Random random, Context c) {
                        int lo = min.resolve(c);
                        int hi = max.resolve(c);
                        if (hi - lo - inner + 1 <= 0) {
                            warn(this, lo, hi);
                            return lo;
                        }
                        int upper = nextInt(random, lo + inner, hi);
                        int biasedUpper = nextInt(random, lo, upper - 1);
                        return nextInt(random, lo, biasedUpper - 1 + inner);
                    }

                    @Override
                    public String toString() {
                        return "very_biased_to_bottom(" + min + ", " + max + ", " + inner + ")";
                    }
                };
            }
            case "minecraft:trapezoid": {
                final Anchor min = Anchor.read(o.get("min_inclusive"));
                final Anchor max = Anchor.read(o.get("max_inclusive"));
                final int plateau = o.has("plateau") ? o.get("plateau").getAsInt() : 0;
                return new Height() {
                    @Override
                    public int sample(Random random, Context c) {
                        int lo = min.resolve(c);
                        int hi = max.resolve(c);
                        if (lo > hi) {
                            warn(this, lo, hi);
                            return lo;
                        }
                        int range = hi - lo;
                        if (plateau >= range) {
                            return betweenInclusive(random, lo, hi);
                        }
                        int plateauStart = (range - plateau) / 2;
                        int plateauEnd = range - plateauStart;
                        return lo + betweenInclusive(random, 0, plateauEnd) + betweenInclusive(random, 0, plateauStart);
                    }

                    @Override
                    public String toString() {
                        return "trapezoid(" + min + ", " + max + ", " + plateau + ")";
                    }
                };
            }
            case "minecraft:weighted_list": {
                final List<Height> heights = new ArrayList<Height>();
                final List<Integer> weights = new ArrayList<Integer>();
                int sum = 0;
                for (JsonElement e : o.getAsJsonArray("distribution")) {
                    JsonObject w = e.getAsJsonObject();
                    heights.add(read(w.get("data")));
                    int weight = w.get("weight").getAsInt();
                    weights.add(weight);
                    sum += weight;
                }
                if (sum <= 0) {
                    throw new IllegalArgumentException("Weighted list has no elements");
                }
                final int total = sum;
                return new Height() {
                    @Override
                    public int sample(Random random, Context c) {
                        // Today's WeightedList.getRandomOrThrow.
                        int selection = random.nextInt(total);
                        for (int i = 0; i < heights.size(); i++) {
                            selection -= weights.get(i);
                            if (selection < 0) {
                                return heights.get(i).sample(random, c);
                            }
                        }
                        throw new IllegalStateException();
                    }

                    @Override
                    public String toString() {
                        return "weighted_list" + heights;
                    }
                };
            }
            default:
                throw new IllegalArgumentException("Unknown height provider type " + type);
        }
    }

    public static Height constant(final Anchor value) {
        return new Height() {
            @Override
            public int sample(Random random, Context c) {
                return value.resolve(c);
            }

            @Override
            public String toString() {
                return "constant(" + value + ")";
            }
        };
    }

    static int betweenInclusive(Random random, int min, int maxInclusive) {
        return random.nextInt(maxInclusive - min + 1) + min;
    }

    static int nextInt(Random random, int minInclusive, int maxInclusive) {
        return minInclusive >= maxInclusive ? minInclusive : random.nextInt(maxInclusive - minInclusive + 1) + minInclusive;
    }

    private static void warn(Height h, int lo, int hi) {
        RetroFutureCore.LOGGER.debug("Empty height range: {} ({} to {})", h, lo, hi);
    }
}
