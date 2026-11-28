package io.github.rayanecs.binarycalculator.ui.viewmodel;

import io.github.rayanecs.binarycalculator.core.alu.Alu;
import io.github.rayanecs.binarycalculator.core.alu.AluResult;
import io.github.rayanecs.binarycalculator.core.alu.BitWord;
import io.github.rayanecs.binarycalculator.core.alu.Flags;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
import io.github.rayanecs.binarycalculator.core.trace.Trace;
import java.util.Objects;
import java.util.Optional;

/** Holds calculator input, result, error, and mode state without a JavaFX scene graph. */
public final class CalculatorViewModel {
    private static final String ZERO_INPUT = "0".repeat(BitWord.WIDTH);

    private final ClipboardPort clipboard;
    private String aBits = ZERO_INPUT;
    private String bBits = ZERO_INPUT;
    private String operator = "+";
    private Mode mode = Mode.SIGNED;
    private Operand focusedOperand;
    private int focusedBit = -1;
    private AluResult result;
    private String errorMessage;

    /** Creates a calculator model with the supplied clipboard boundary. */
    public CalculatorViewModel(ClipboardPort clipboard) {
        this.clipboard = Objects.requireNonNull(clipboard, "clipboard");
    }

    /** Identifies one of the editable input words. */
    public enum Operand {
        /** The first input. */
        A,
        /** The second input. */
        B
    }

    /** Returns A as a fixed-width binary word. */
    public String aBits() {
        return aBits;
    }

    /** Returns B as a fixed-width binary word. */
    public String bBits() {
        return bBits;
    }

    /** Returns the selected arithmetic operator. */
    public String operator() {
        return operator;
    }

    /** Returns the current number interpretation. */
    public Mode mode() {
        return mode;
    }

    /** Returns A's decimal equivalent under the selected mode. */
    public int decimalA() {
        return decimalValue(aBits);
    }

    /** Returns B's decimal equivalent under the selected mode. */
    public int decimalB() {
        return decimalValue(bBits);
    }

    /** Sets an input word, padding shorter binary strings with leading zeros. */
    public void setInputBits(Operand operand, String bits) {
        Objects.requireNonNull(operand, "operand");
        String fixedWidth = BitWord.fromBinary(bits).toFixedWidthBinary();
        if (operand == Operand.A) {
            aBits = fixedWidth;
        } else {
            bBits = fixedWidth;
        }
        invalidateResult();
    }

    /** Toggles a bit and gives that bit keyboard focus. Bit zero is the least significant bit. */
    public void clickBit(Operand operand, int bit) {
        Objects.requireNonNull(operand, "operand");
        checkBit(bit);
        StringBuilder input = new StringBuilder(inputBits(operand));
        int characterIndex = BitWord.WIDTH - 1 - bit;
        input.setCharAt(characterIndex, input.charAt(characterIndex) == '1' ? '0' : '1');
        setInputBits(operand, input.toString());
        focusedOperand = operand;
        focusedBit = bit;
    }

    /** Selects a supported operator. */
    public void setOperator(String operator) {
        Objects.requireNonNull(operator, "operator");
        if (!operator.matches("[+\\-*/%]")) {
            throw new IllegalArgumentException("Unsupported operator: " + operator);
        }
        this.operator = operator;
        invalidateResult();
    }

    /** Changes number interpretation and refreshes any previously computed state. */
    public void setMode(Mode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
        invalidateResult();
    }

    /** Switches between signed and unsigned interpretation. */
    public void toggleMode() {
        setMode(mode == Mode.SIGNED ? Mode.UNSIGNED : Mode.SIGNED);
    }

    /** Sets a focused bit for a binary key, computes on Enter, and ignores other keys. */
    public void pressKey(String key) {
        Objects.requireNonNull(key, "key");
        if ("Enter".equals(key)) {
            compute();
        } else if (("0".equals(key) || "1".equals(key)) && focusedOperand != null) {
            StringBuilder input = new StringBuilder(inputBits(focusedOperand));
            int characterIndex = BitWord.WIDTH - 1 - focusedBit;
            input.setCharAt(characterIndex, key.charAt(0));
            setInputBits(focusedOperand, input.toString());
        }
    }

    /** Computes the selected operation through the core ALU. */
    public void compute() {
        invalidateResult();
        try {
            result = Alu.execute(BitWord.fromBinary(aBits), BitWord.fromBinary(bBits), operator, mode);
        } catch (ArithmeticException exception) {
            errorMessage = exception.getMessage();
        }
    }

    /** Returns the formatted result, or {@code null} when no result is available. */
    public String resultText() {
        if (result == null) {
            return null;
        }
        String bits = result.result().toBinaryString();
        if ("+".equals(operator) && result.carryCell()) {
            return "1" + bits;
        }
        if ("/".equals(operator)) {
            return bits + "." + result.divisionDetails().orElseThrow().fractionalBits();
        }
        return bits;
    }

    /** Returns the computed flags, or {@code null} when no result is available. */
    public Flags flags() {
        return result == null ? null : result.flags();
    }

    /** Returns the current gate trace, if the last calculation succeeded. */
    public Optional<Trace> trace() {
        return result == null ? Optional.empty() : Optional.of(result.trace());
    }

    /** Returns the current arithmetic error message, if any. */
    public String errorMessage() {
        return errorMessage;
    }

    /** Copies the displayed result when one is available. */
    public void copyResult() {
        String text = resultText();
        if (text != null) {
            clipboard.copy(text);
        }
    }

    /** Clears both words and the current result or error. */
    public void clear() {
        aBits = ZERO_INPUT;
        bBits = ZERO_INPUT;
        focusedOperand = null;
        focusedBit = -1;
        invalidateResult();
    }

    private int decimalValue(String bits) {
        int value = Integer.parseInt(bits, 2);
        return mode == Mode.SIGNED && value >= 0x8000 ? value - 0x1_0000 : value;
    }

    private String inputBits(Operand operand) {
        return operand == Operand.A ? aBits : bBits;
    }

    private void invalidateResult() {
        result = null;
        errorMessage = null;
    }

    private void checkBit(int bit) {
        if (bit < 0 || bit >= BitWord.WIDTH) {
            throw new IndexOutOfBoundsException("Bit position must be between 0 and 15.");
        }
    }
}
