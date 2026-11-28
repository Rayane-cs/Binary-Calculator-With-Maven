package io.github.rayanecs.binarycalculator.bdd.oracle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.rayanecs.binarycalculator.core.alu.Alu;
import io.github.rayanecs.binarycalculator.core.alu.AluResult;
import io.github.rayanecs.binarycalculator.core.alu.BitWord;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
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

    private String toFixedWidthBinary(int value) {
        String binary = Integer.toBinaryString(value);
        return "0".repeat(16 - binary.length()) + binary;
    }
}
