package io.github.rayanecs.binarycalculator.core.trace;

import java.util.List;

/** Events that occur together on one animation tick. */
public record TraceTick(int tick, List<TraceEvent> events) {
    /** Creates a tick containing only events assigned to that tick. */
    public TraceTick {
        if (tick < 0) {
            throw new IllegalArgumentException("A trace tick cannot be negative.");
        }
        events = List.copyOf(events);
        if (events.stream().anyMatch(event -> event.tick() != tick)) {
            throw new IllegalArgumentException("Every event must match its containing tick.");
        }
    }
}
