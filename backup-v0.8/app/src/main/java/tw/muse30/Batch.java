package tw.muse30;

import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Set;

// All calls run on the UI thread. Each target can finish only once per batch.
final class Batch {
    static final int SIZE = 30;
    private final ArrayDeque<Integer> pending = new ArrayDeque<>();
    private final Set<Integer> active = new LinkedHashSet<>();
    private final int limit;

    Batch(Set<Integer> targets, int parallelism) {
        if (parallelism < 1 || parallelism > SIZE) throw new IllegalArgumentException();
        limit = parallelism;
        for (int id : targets) {
            if (id < 1 || id > SIZE) throw new IllegalArgumentException();
            pending.add(id);
        }
    }

    Integer next() {
        if (active.size() >= limit || pending.isEmpty()) return null;
        int id = pending.remove();
        active.add(id);
        return id;
    }

    boolean finish(int id) { return active.remove(id); }
    boolean done() { return active.isEmpty() && pending.isEmpty(); }

    Set<Integer> cancel() {
        Set<Integer> outstanding = new LinkedHashSet<>(active);
        outstanding.addAll(pending);
        active.clear();
        pending.clear();
        return outstanding;
    }
}
