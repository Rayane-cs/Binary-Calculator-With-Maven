package io.github.rayanecs.binarycalculator.core.trace;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** Immutable ordered gate events and narration for one calculation. */
public record Trace(List<TraceTick> ticks, List<NarrationEntry> narrationEntries) {
    /** Creates an immutable trace with ordered ticks and narration. */
    public Trace {
        ticks = List.copyOf(ticks);
        narrationEntries = List.copyOf(narrationEntries);
        int previousTick = -1;
        for (TraceTick tick : ticks) {
            if (tick.tick() <= previousTick) {
                throw new IllegalArgumentException("Trace ticks must be strictly increasing.");
            }
            previousTick = tick.tick();
        }
        previousTick = -1;
        for (NarrationEntry entry : narrationEntries) {
            if (entry.tick() < previousTick) {
                throw new IllegalArgumentException("Narration entries must be ordered by tick.");
            }
            previousTick = entry.tick();
        }
    }

    /** Groups gate events into ascending ticks while preserving event order within each tick. */
    public static Trace fromEvents(List<TraceEvent> events, List<NarrationEntry> narrationEntries) {
        Objects.requireNonNull(events, "events");
        Map<Integer, List<TraceEvent>> groupedEvents = new TreeMap<>();
        for (TraceEvent event : events) {
            groupedEvents.computeIfAbsent(event.tick(), ignored -> new ArrayList<>()).add(event);
        }

        List<TraceTick> ticks = new ArrayList<>(groupedEvents.size());
        for (Map.Entry<Integer, List<TraceEvent>> group : groupedEvents.entrySet()) {
            ticks.add(new TraceTick(group.getKey(), group.getValue()));
        }
        return new Trace(ticks, narrationEntries);
    }
}
