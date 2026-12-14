package com.canoestudio.retrofuturecore.tweak;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

public final class TweakList<T> {

    private enum Kind { ADD, REMOVE, REMOVE_ALL }

    private static final class Op<T> {
        final Kind kind;
        final T entry;
        final Predicate<? super T> filter;

        Op(Kind kind, T entry, Predicate<? super T> filter) {
            this.kind = kind;
            this.entry = entry;
            this.filter = filter;
        }

        boolean removes(T candidate) {
            return this.kind == Kind.REMOVE_ALL || (this.kind == Kind.REMOVE && this.filter.test(candidate));
        }
    }

    private final List<Op<T>> ops = new ArrayList<Op<T>>();
    private int changes;

    public synchronized void add(T entry) {
        this.ops.add(new Op<T>(Kind.ADD, entry, null));
        this.changes++;
    }

    public synchronized void remove(Predicate<? super T> filter) {
        this.ops.add(new Op<T>(Kind.REMOVE, null, filter));
        this.changes++;
    }

    public synchronized void removeAll() {
        this.ops.add(new Op<T>(Kind.REMOVE_ALL, null, null));
        this.changes++;
    }

    public synchronized boolean isEmpty() {
        return this.ops.isEmpty();
    }

    public synchronized int changes() {
        return this.changes;
    }

    public synchronized boolean keeps(T own) {
        for (Op<T> op : this.ops) {
            if (op.removes(own)) {
                return false;
            }
        }
        return true;
    }

    public synchronized List<T> added() {
        List<T> out = new ArrayList<T>();
        for (int i = 0; i < this.ops.size(); i++) {
            Op<T> op = this.ops.get(i);
            if (op.kind == Kind.ADD && !removedAfter(i, op.entry)) {
                out.add(op.entry);
            }
        }
        return out;
    }

    public synchronized List<T> apply(Collection<? extends T> own) {
        List<T> out = new ArrayList<T>();
        for (T entry : own) {
            if (keeps(entry)) {
                out.add(entry);
            }
        }
        out.addAll(added());
        return out;
    }

    private boolean removedAfter(int index, T entry) {
        for (int i = index + 1; i < this.ops.size(); i++) {
            if (this.ops.get(i).removes(entry)) {
                return true;
            }
        }
        return false;
    }
}
