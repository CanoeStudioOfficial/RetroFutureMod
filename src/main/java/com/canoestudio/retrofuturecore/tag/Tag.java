package com.canoestudio.retrofuturecore.tag;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public abstract class Tag<T> {

    private final TagRegistry registry;
    private final ResourceLocation id;
    private volatile Contents<T> contents;

    protected Tag(TagRegistry registry, ResourceLocation id) {
        this.registry = registry;
        this.id = id;
    }

    protected static final class Contents<T> {
        final Set<T> whole = Collections.newSetFromMap(new IdentityHashMap<T, Boolean>());
        final Map<T, BitSet> metas = new IdentityHashMap<T, BitSet>();
        final Set<T> values = new LinkedHashSet<T>();
        boolean defined;
        boolean failed;
        boolean players;
        final List<String> missing = new ArrayList<String>();
        int generation = -1;

        void addWhole(T value) {
            this.whole.add(value);
            this.metas.remove(value);
            this.values.add(value);
        }

        void addMeta(T value, int meta) {
            if (this.whole.contains(value)) {
                return;
            }
            BitSet bits = this.metas.get(value);
            if (bits == null) {
                bits = new BitSet();
                this.metas.put(value, bits);
            }
            bits.set(meta);
            this.values.add(value);
        }

        void addAll(Contents<T> other) {
            this.players |= other.players;
            for (T v : other.whole) {
                addWhole(v);
            }
            for (Map.Entry<T, BitSet> e : other.metas.entrySet()) {
                for (int m = e.getValue().nextSetBit(0); m >= 0; m = e.getValue().nextSetBit(m + 1)) {
                    addMeta(e.getKey(), m);
                }
            }
        }

        void clear() {
            this.whole.clear();
            this.metas.clear();
            this.values.clear();
            this.players = false;
        }
    }

    public final ResourceLocation id() {
        return this.id;
    }

    public final TagRegistry registry() {
        return this.registry;
    }

    public boolean contains(T value) {
        return value != null && contents().values.contains(value);
    }

    public boolean contains(T value, int meta) {
        if (value == null) {
            return false;
        }
        Contents<T> c = contents();
        if (c.whole.contains(value)) {
            return true;
        }
        BitSet bits = c.metas.get(value);
        return bits != null && meta >= 0 && bits.get(meta);
    }

    public boolean containsAll(T value) {
        return value != null && contents().whole.contains(value);
    }

    public Set<T> values() {
        return Collections.unmodifiableSet(contents().values);
    }

    public BitSet metadata(T value) {
        Contents<T> c = contents();
        if (c.whole.contains(value)) {
            return null;
        }
        BitSet bits = c.metas.get(value);
        return bits == null ? new BitSet() : (BitSet) bits.clone();
    }

    public boolean isEmpty() {
        return contents().values.isEmpty();
    }

    public boolean exists() {
        return contents().defined;
    }

    public boolean failed() {
        return contents().failed;
    }

    public List<String> missing() {
        return Collections.unmodifiableList(contents().missing);
    }

    final Contents<T> contents() {
        Contents<T> c = this.contents;
        if (c != null && c.generation == Tags.generation()) {
            return c;
        }
        synchronized (Tags.LOCK) {
            return contents(new LinkedHashSet<String>());
        }
    }

    final Contents<T> contents(Set<String> visiting) {
        int gen = Tags.generation();
        Contents<T> c = this.contents;
        if (c != null && c.generation == gen) {
            return c;
        }
        String key = this.registry + " #" + this.id;
        if (!visiting.add(key)) {
            RetroFutureCore.LOGGER.error("Tag #{} ({}) includes itself: {}.", this.id, this.registry, visiting);
            Contents<T> cycle = new Contents<T>();
            cycle.failed = true;
            cycle.missing.add("#" + this.id + " (a loop)");
            return cycle;
        }
        try {
            c = build(visiting);
        } finally {
            visiting.remove(key);
        }
        c.generation = gen;
        this.contents = c;
        return c;
    }

    protected Contents<T> build(Set<String> visiting) {
        Contents<T> out = new Contents<T>();
        List<TagEntry> base = Tags.base(this.registry, this.id.toString());
        TagFiles.Merged merged = TagFiles.read(this.registry.folders(), this.id.toString(), base);
        out.defined = !base.isEmpty() || merged.anyFile;
        for (TagEntry e : merged.entries) {
            boolean found;
            if (e.tag) {
                Tag<T> other = Tags.get(this.registry, e.id);
                Contents<T> oc = other.contents(visiting);
                found = oc.defined;
                if (found) {
                    out.addAll(oc);
                }
            } else {
                try {
                    found = add(e, out);
                } catch (RuntimeException ex) {
                    RetroFutureCore.LOGGER.error("Tag #{} ({}): entry {} ({}) cannot be used: {}", this.id, this.registry, e,
                            e.source, ex.getMessage());
                    found = false;
                }
            }
            if (!found && e.required) {
                out.missing.add(e.toString() + " (" + e.source + ")");
            }
        }
        if (!out.missing.isEmpty()) {
            // Load complete names every such tag in one line; this is for debug.log.
            RetroFutureCore.LOGGER.debug("Tag #{} ({}) lacks {}, which this game does not have; it keeps the rest.", this.id,
                    this.registry, out.missing);
            out.failed = true;
        }
        return out;
    }

    protected abstract boolean add(TagEntry entry, Contents<T> out);

    @Override
    public String toString() {
        return "#" + this.id + " (" + this.registry + ")";
    }
}
