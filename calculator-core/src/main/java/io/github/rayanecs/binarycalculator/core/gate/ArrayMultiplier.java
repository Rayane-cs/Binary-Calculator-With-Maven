package io.github.rayanecs.binarycalculator.core.gate;

import io.github.rayanecs.binarycalculator.core.alu.BitWord;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
import io.github.rayanecs.binarycalculator.core.trace.NarrationEntry;
import io.github.rayanecs.binarycalculator.core.trace.Trace;
import io.github.rayanecs.binarycalculator.core.trace.TraceEvent;
import io.github.rayanecs.binarycalculator.core.trace.TraceEvent.GateType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Multiplies 16-bit operands with an AND matrix and shifted ripple-adder rows. */
public final class ArrayMultiplier {
    private static final int PRODUCT_WIDTH = 32;

    private ArrayMultiplier() {
    }

    /** Returns the low word, carry bit, overflow flag, and gate trace for multiplication. */
    public static Result multiply(BitWord a, BitWord b, Mode mode) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        Objects.requireNonNull(mode, "mode");

        List<TraceEvent> events = inputEvents(a, b);
        List<NarrationEntry> narration = new ArrayList<>();
        narration.add(new NarrationEntry(
                0,
                NarrationEntry.Phase.LOAD,
                "Loaded A=" + a.toFixedWidthBinary() + " and B=" + b.toFixedWidthBinary() + "."));

        boolean signed = mode == Mode.SIGNED;
        boolean negativeA = signed && a.mostSignificantBit();
        boolean negativeB = signed && b.mostSignificantBit();
        boolean negativeProduct = false;
        if (signed) {
            TraceEvent sign = Gate.XOR.evaluateAndTrace(
                    "product-sign.xor", List.of("a[15]", "b[15]"), "product-sign", 1,
                    a.mostSignificantBit(), b.mostSignificantBit());
            events.add(sign);
            negativeProduct = sign.value();
        }

        Magnitude magnitudeA = negativeA ? magnitude(a, "a", events) : new Magnitude(a, "a");
        Magnitude magnitudeB = negativeB ? magnitude(b, "b", events) : new Magnitude(b, "b");
        if (negativeA || negativeB) {
            narration.add(new NarrationEntry(
                    1, NarrationEntry.Phase.INVERT, "Invert each negative operand with NOT gates."));
            if (negativeA) {
                narration.add(new NarrationEntry(
                        2, NarrationEntry.Phase.ADD, "Add 1 to inverted A through a half-adder carry chain."));
            }
            if (negativeB) {
                narration.add(new NarrationEntry(
                        2, NarrationEntry.Phase.ADD, "Add 1 to inverted B through a half-adder carry chain."));
            }
        }

        int partialProductsTick = negativeA || negativeB ? BitWord.WIDTH + 2 : 1;
        boolean[][] partialRows = partialProducts(
                magnitudeA, magnitudeB, partialProductsTick, events);
        narration.add(new NarrationEntry(
                partialProductsTick,
                NarrationEntry.Phase.PARTIAL_PRODUCTS,
                "Evaluate the 16 by 16 AND matrix to form all partial products."));

        boolean[] productBits = partialRows[0].clone();
        String[] productWires = new String[PRODUCT_WIDTH];
        for (int position = 0; position < PRODUCT_WIDTH; position++) {
            productWires[position] = partialWireId(0, position);
        }

        int rowStartTick = partialProductsTick;
        for (int row = 1; row < BitWord.WIDTH; row++) {
            narration.add(new NarrationEntry(
                    rowStartTick,
                    NarrationEntry.Phase.SUM_ROWS,
                    "Add shifted partial-product row " + row + " to the running product."));
            boolean[] rowSum = productBits.clone();
            boolean carry = false;
            for (int position = row; position < PRODUCT_WIDTH; position++) {
                boolean left = productBits[position];
                boolean right = partialRows[row][position];
                String carryInWireId = position == row ? "zero" : sumCarryWireId(row, position);
                String sumWireId = productWireId(row, position);
                String carryOutWireId = sumCarryWireId(row, position + 1);
                AdderResult cell = FullAdder.addTraced(
                        left,
                        right,
                        carry,
                        "sum-row[" + row + "].fa[" + position + "]",
                        productWires[position],
                        partialWireId(row, position),
                        carryInWireId,
                        sumWireId,
                        carryOutWireId,
                        rowStartTick + 1,
                        rowStartTick + position - row + 1,
                        events);
                rowSum[position] = cell.sum();
                productWires[position] = sumWireId;
                carry = cell.carry();
            }
            productBits = rowSum;
            rowStartTick += PRODUCT_WIDTH - row;
        }

        int productReadyTick = rowStartTick;
        if (negativeProduct) {
            productBits = negateProduct(productBits, productWires, productReadyTick, events, narration);
            productWires = signedProductWireIds();
            productReadyTick += PRODUCT_WIDTH + 1;
        }

        boolean overflow = overflows(productBits, mode);
        boolean carryOut = productBits[BitWord.WIDTH];
        BitWord word = BitWord.fromLeastSignificantFirst(Arrays.copyOf(productBits, BitWord.WIDTH));
        narration.add(new NarrationEntry(
                productReadyTick,
                NarrationEntry.Phase.RESULT,
                "Low 16-bit result is " + word.toBinaryString() + ", overflow " + bitText(overflow) + "."));
        return new Result(word, carryOut, overflow, Trace.fromEvents(events, narration));
    }

    private static List<TraceEvent> inputEvents(BitWord a, BitWord b) {
        List<TraceEvent> events = new ArrayList<>();
        for (int position = 0; position < BitWord.WIDTH; position++) {
            String aWireId = "a[" + position + "]";
            String bWireId = "b[" + position + "]";
            events.add(new TraceEvent("input." + aWireId, GateType.INPUT, List.of(), aWireId, a.bitAt(position), 0));
            events.add(new TraceEvent("input." + bWireId, GateType.INPUT, List.of(), bWireId, b.bitAt(position), 0));
        }
        events.add(new TraceEvent("constant.zero", GateType.INPUT, List.of(), "zero", false, 0));
        return events;
    }

    private static Magnitude magnitude(BitWord operand, String name, List<TraceEvent> events) {
        boolean[] invertedBits = new boolean[BitWord.WIDTH];
        for (int position = 0; position < BitWord.WIDTH; position++) {
            String inputWireId = name + "[" + position + "]";
            String invertedWireId = "not-" + name + "[" + position + "]";
            TraceEvent inversion = Gate.NOT.evaluateAndTrace(
                    "magnitude-" + name + ".not[" + position + "]",
                    List.of(inputWireId),
                    invertedWireId,
                    1,
                    operand.bitAt(position));
            events.add(inversion);
            invertedBits[position] = inversion.value();
        }

        boolean[] magnitudeBits = new boolean[BitWord.WIDTH];
        boolean carry = true;
        for (int position = 0; position < BitWord.WIDTH; position++) {
            String carryInWireId = position == 0 ? name + "[15]" : magnitudeCarryWireId(name, position);
            AdderResult cell = HalfAdder.addTraced(
                    invertedBits[position],
                    carry,
                    "magnitude-" + name + ".increment[" + position + "]",
                    "not-" + name + "[" + position + "]",
                    carryInWireId,
                    "magnitude-" + name + "[" + position + "]",
                    magnitudeCarryWireId(name, position + 1),
                    position + 2,
                    events);
            magnitudeBits[position] = cell.sum();
            carry = cell.carry();
        }
        return new Magnitude(BitWord.fromLeastSignificantFirst(magnitudeBits), "magnitude-" + name);
    }

    private static boolean[][] partialProducts(
            Magnitude a, Magnitude b, int tick, List<TraceEvent> events) {
        boolean[][] rows = new boolean[BitWord.WIDTH][PRODUCT_WIDTH];
        for (int row = 0; row < BitWord.WIDTH; row++) {
            for (int column = 0; column < BitWord.WIDTH; column++) {
                int position = row + column;
                TraceEvent partial = Gate.AND.evaluateAndTrace(
                        "partial-product[" + row + "][" + column + "]",
                        List.of(a.wirePrefix() + "[" + column + "]", b.wirePrefix() + "[" + row + "]"),
                        partialWireId(row, position),
                        tick,
                        a.word().bitAt(column),
                        b.word().bitAt(row));
                events.add(partial);
                rows[row][position] = partial.value();
            }
        }
        return rows;
    }

    private static String partialWireId(int row, int position) {
        int column = position - row;
        return column < 0 || column >= BitWord.WIDTH ? "zero" : "partial[" + row + "][" + position + "]";
    }

    private static String productWireId(int row, int position) {
        return "product[" + row + "][" + position + "]";
    }

    private static String sumCarryWireId(int row, int position) {
        return "sum-row[" + row + "].carry[" + position + "]";
    }

    private static String magnitudeCarryWireId(String name, int position) {
        return "magnitude-" + name + ".carry[" + position + "]";
    }

    private static boolean[] negateProduct(
            boolean[] magnitude, String[] magnitudeWires, int startTick, List<TraceEvent> events,
            List<NarrationEntry> narration) {
        boolean[] invertedBits = new boolean[PRODUCT_WIDTH];
        for (int position = 0; position < PRODUCT_WIDTH; position++) {
            String invertedWireId = "not-product[" + position + "]";
            TraceEvent inversion = Gate.NOT.evaluateAndTrace(
                    "negative-product.not[" + position + "]",
                    List.of(magnitudeWires[position]),
                    invertedWireId,
                    startTick + 1,
                    magnitude[position]);
            events.add(inversion);
            invertedBits[position] = inversion.value();
        }
        narration.add(new NarrationEntry(
                startTick + 1, NarrationEntry.Phase.INVERT, "Invert the 32-bit magnitude product."));

        boolean[] product = new boolean[PRODUCT_WIDTH];
        boolean carry = true;
        for (int position = 0; position < PRODUCT_WIDTH; position++) {
            String carryInWireId = position == 0 ? "product-sign" : "negative-product.carry[" + position + "]";
            AdderResult cell = HalfAdder.addTraced(
                    invertedBits[position],
                    carry,
                    "negative-product.increment[" + position + "]",
                    "not-product[" + position + "]",
                    carryInWireId,
                    "signed-product[" + position + "]",
                    "negative-product.carry[" + (position + 1) + "]",
                    startTick + position + 2,
                    events);
            product[position] = cell.sum();
            carry = cell.carry();
        }
        narration.add(new NarrationEntry(
                startTick + 2, NarrationEntry.Phase.ADD, "Add 1 through a half-adder carry chain."));
        return product;
    }

    private static String[] signedProductWireIds() {
        String[] wireIds = new String[PRODUCT_WIDTH];
        for (int position = 0; position < PRODUCT_WIDTH; position++) {
            wireIds[position] = "signed-product[" + position + "]";
        }
        return wireIds;
    }

    private static boolean overflows(boolean[] product, Mode mode) {
        boolean expectedHighBit = mode == Mode.SIGNED && product[BitWord.WIDTH - 1];
        for (int position = BitWord.WIDTH; position < PRODUCT_WIDTH; position++) {
            if (product[position] != expectedHighBit) {
                return true;
            }
        }
        return false;
    }

    private static String bitText(boolean bit) {
        return bit ? "1" : "0";
    }

    private record Magnitude(BitWord word, String wirePrefix) {
    }

    /** The low word, product carry bit, overflow flag, and trace. */
    public record Result(BitWord word, boolean carryOut, boolean overflow, Trace trace) {
        /** Creates a multiplication result. */
        public Result {
            Objects.requireNonNull(word, "word");
            Objects.requireNonNull(trace, "trace");
        }
    }
}
