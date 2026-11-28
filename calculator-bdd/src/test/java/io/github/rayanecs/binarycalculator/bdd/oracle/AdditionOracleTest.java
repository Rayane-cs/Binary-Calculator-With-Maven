package io.github.rayanecs.binarycalculator.bdd.oracle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.rayanecs.binarycalculator.core.alu.Alu;
import io.github.rayanecs.binarycalculator.core.alu.AluResult;
import io.github.rayanecs.binarycalculator.core.alu.BitWord;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
import io.github.rayanecs.binarycalculator.core.trace.NarrationEntry;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Compares gate-level arithmetic with Java arithmetic for random and boundary inputs. */
public class AdditionOracleTest {
    private static final int WORD_MASK = 0xFFFF;
    private static final int SIGN_BIT = 0x8000;
    private static final int MODULUS = 0x1_0000;
    private static final int RANDOM_PAIRS_PER_MODE = 100_000;
    private static final int[] EDGE_VALUES = {
        0x0000, 0x0001, 0x0002, 0x7FFD, 0x7FFE, 0x7FFF, 0x8000, 0x8001, 0xFFFE, 0xFFFF
    };

    @Test
    void arithmeticMatchesJavaOracleForBothModesAndEdgeValues() {
        for (Mode mode : Mode.values()) {
            verifyEdgeValues(mode);
            verifyRandomValues(mode);
        }
    }

    private void verifyEdgeValues(Mode mode) {
        for (int a : EDGE_VALUES) {
            for (int b : EDGE_VALUES) {
                assertMatchesOracle(a, b, mode);
            }
        }
    }

    private void verifyRandomValues(Mode mode) {
        Random random = new Random(0xADD1_7100L + mode.ordinal());
        for (int pair = 0; pair < RANDOM_PAIRS_PER_MODE; pair++) {
            assertMatchesOracle(random.nextInt(MODULUS), random.nextInt(MODULUS), mode);
        }
    }

    private void assertMatchesOracle(int aValue, int bValue, Mode mode) {
        assertMatchesOracle(aValue, bValue, mode, "+");
        assertMatchesOracle(aValue, bValue, mode, "-");
        assertMatchesOracle(aValue, bValue, mode, "*");
        assertDivisionMatchesOracle(aValue, bValue, mode);
    }

    private void assertMatchesOracle(int aValue, int bValue, Mode mode, String operator) {
        boolean subtraction = "-".equals(operator);
        boolean multiplication = "*".equals(operator);
        long fullResult = multiplication
                ? (long) aValue * bValue
                : subtraction ? aValue - bValue : aValue + bValue;
        int lowWord = (int) (fullResult & WORD_MASK);
        int signedA = aValue >= SIGN_BIT ? aValue - MODULUS : aValue;
        int signedB = bValue >= SIGN_BIT ? bValue - MODULUS : bValue;
        long signedResult = multiplication
                ? (long) signedA * signedB
                : subtraction ? signedA - signedB : signedA + signedB;
        boolean carry = subtraction
                ? aValue >= bValue
                : (fullResult & MODULUS) != 0;
        if (multiplication && mode == Mode.SIGNED) {
            carry = (signedResult & MODULUS) != 0;
        }
        boolean overflow;
        if (mode == Mode.UNSIGNED) {
            overflow = subtraction ? aValue < bValue : multiplication ? fullResult > WORD_MASK : carry;
        } else {
            overflow = signedResult < -SIGN_BIT || signedResult >= SIGN_BIT;
        }

        AluResult actual = Alu.execute(
                BitWord.fromBinary(toFixedWidthBinary(aValue)),
                BitWord.fromBinary(toFixedWidthBinary(bValue)),
                operator,
                mode);

        assertEquals(toFixedWidthBinary(lowWord), actual.result().toFixedWidthBinary());
        assertEquals(carry, actual.carryCell());
        assertEquals(carry, actual.flags().carry());
        assertEquals(overflow, actual.flags().overflow());
        assertEquals(lowWord == 0, actual.flags().zero());
        assertEquals((lowWord & SIGN_BIT) != 0, actual.flags().negative());
    }

    private void assertDivisionMatchesOracle(int aValue, int bValue, Mode mode) {
        BitWord a = BitWord.fromBinary(toFixedWidthBinary(aValue));
        BitWord b = BitWord.fromBinary(toFixedWidthBinary(bValue));
        if (bValue == 0) {
            assertThrows(ArithmeticException.class, () -> Alu.execute(a, b, "/", mode));
            assertThrows(ArithmeticException.class, () -> Alu.execute(a, b, "%", mode));
            return;
        }

        int dividend = mode == Mode.SIGNED ? signedValue(aValue) : aValue;
        int divisor = mode == Mode.SIGNED ? signedValue(bValue) : bValue;
        int quotient = dividend / divisor;
        int remainder = dividend % divisor;
        int fractionalValue = 0;
        int fractionalRemainder = Math.abs(remainder);
        int absoluteDivisor = Math.abs(divisor);
        for (int bit = 0; bit < 2; bit++) {
            fractionalRemainder *= 2;
            boolean set = fractionalRemainder >= absoluteDivisor;
            fractionalValue = fractionalValue * 2 + (set ? 1 : 0);
            if (set) {
                fractionalRemainder -= absoluteDivisor;
            }
        }

        boolean negative = (dividend < 0) != (divisor < 0);
        int encodedFixedPoint = (int) (quotient * 4L + (negative ? -fractionalValue : fractionalValue)) & 0x3FFFF;
        int integerBits = encodedFixedPoint >>> 2;
        String expectedDisplay = BitWord.fromBinary(toFixedWidthBinary(integerBits)).toBinaryString()
                + "." + twoBitString(encodedFixedPoint & 3);
        String expectedRemainder = BitWord.fromBinary(toFixedWidthBinary(remainder & WORD_MASK)).toBinaryString();

        AluResult division = Alu.execute(a, b, "/", mode);
        String summary = divideSummary(division);
        AluResult.DivisionDetails details = division.divisionDetails().orElseThrow();
        assertEquals(expectedDisplay, division.result().toBinaryString() + "." + details.fractionalBits());
        assertEquals(expectedRemainder, details.remainder().toBinaryString());
        assertTrue(summary.contains(expectedDisplay));
        assertTrue(summary.contains("remainder " + expectedRemainder));
        boolean overflow = mode == Mode.SIGNED && (quotient < -SIGN_BIT || quotient >= SIGN_BIT);
        assertEquals(overflow, division.flags().overflow());

        AluResult modulo = Alu.execute(a, b, "%", mode);
        assertEquals(expectedRemainder, modulo.result().toBinaryString());
    }

    private int signedValue(int value) {
        return value >= SIGN_BIT ? value - MODULUS : value;
    }

    private String twoBitString(int value) {
        return value < 2 ? "0" + value : Integer.toBinaryString(value);
    }

    private String divideSummary(AluResult result) {
        return result.trace().narrationEntries().stream()
                .filter(entry -> "DIVIDE".equals(entry.phase().name()))
                .map(NarrationEntry::text)
                .findFirst()
                .orElse("");
    }

    private String toFixedWidthBinary(int value) {
        String binary = Integer.toBinaryString(value);
        return "0".repeat(16 - binary.length()) + binary;
    }
}
