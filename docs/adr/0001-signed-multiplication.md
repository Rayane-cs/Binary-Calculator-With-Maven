# ADR 0001: Signed multiplication

## Status

Accepted

## Decision

Use a sign-magnitude wrapper around the unsigned 16 by 16 array multiplier. For each
negative input, invert its 16 bits with NOT gates and add one through half adders. The
array then forms every partial product with an AND gate and accumulates the shifted rows
with full adders. XOR the operand sign bits to determine the product sign. When the sign
is negative, invert the 32-bit magnitude and add one through the same gate primitives.

The trace reports input normalization in `INVERT` and `ADD` phases, the 256 AND cells in
`PARTIAL_PRODUCTS`, each accumulation in `SUM_ROWS`, and final sign correction in
`INVERT` and `ADD` phases when needed. This gives the UI concrete gate events for each
stage while keeping the core independent of JavaFX.

For signed mode, `V` is set when the full product cannot be represented by sign-extending
its low 16 bits. For unsigned mode, `V` is set when any of the upper 16 product bits is
one. The displayed result is always the low 16 bits.

## Consequences

The same array handles both modes, and signed correction remains visible as gate activity.
This is simpler to trace than a separate signed partial-product scheme. Signed inputs
require two's-complement conversion before the array, with an additional conversion when
the result is negative.
