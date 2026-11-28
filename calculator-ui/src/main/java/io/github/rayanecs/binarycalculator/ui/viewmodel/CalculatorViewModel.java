package io.github.rayanecs.binarycalculator.ui.viewmodel;

import io.github.rayanecs.binarycalculator.core.alu.Alu;
import io.github.rayanecs.binarycalculator.core.alu.AluResult;
import io.github.rayanecs.binarycalculator.core.alu.BitWord;
import io.github.rayanecs.binarycalculator.core.alu.Flags;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
import io.github.rayanecs.binarycalculator.core.trace.Trace;
import java.util.Objects;
import java.util.Optional;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;

/** Holds calculator input, result, error, and mode state without a JavaFX scene graph. */
public final class CalculatorViewModel {
    private static final String ZERO_INPUT = "0".repeat(BitWord.WIDTH);

    private final ClipboardPort clipboard;
    private final ReadOnlyStringWrapper aBitsState = new ReadOnlyStringWrapper(ZERO_INPUT);
    private final ReadOnlyStringWrapper bBitsState = new ReadOnlyStringWrapper(ZERO_INPUT);
    private final ReadOnlyStringWrapper operatorState = new ReadOnlyStringWrapper("+");
    private final ReadOnlyObjectWrapper<Mode> modeState = new ReadOnlyObjectWrapper<>(Mode.SIGNED);
    private final ReadOnlyIntegerWrapper decimalAState = new ReadOnlyIntegerWrapper();
    private final ReadOnlyIntegerWrapper decimalBState = new ReadOnlyIntegerWrapper();
    private final ReadOnlyStringWrapper resultBitsState = new ReadOnlyStringWrapper("");
    private final ReadOnlyStringWrapper carryCellState = new ReadOnlyStringWrapper("");
    private final ReadOnlyStringWrapper fractionalBitsState = new ReadOnlyStringWrapper("");
    private final ReadOnlyStringWrapper resultTextState = new ReadOnlyStringWrapper();
    private final ReadOnlyObjectWrapper<Flags> flagsState = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyStringWrapper errorMessageState = new ReadOnlyStringWrapper();
    private final ReadOnlyStringWrapper[] aBitStates = bitStates();
    private final ReadOnlyStringWrapper[] bBitStates = bitStates();
    private final ReadOnlyStringWrapper[] resultBitStates = bitStates();
    private final ReadOnlyStringWrapper[] fractionalBitStates = bitStates();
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
        refreshInputProperties(Operand.A);
        refreshInputProperties(Operand.B);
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

    /** Returns an observable, read-only view of A's fixed-width bits. */
    public ReadOnlyStringProperty aBitsProperty() {
        return aBitsState.getReadOnlyProperty();
    }

    /** Returns B as a fixed-width binary word. */
    public String bBits() {
        return bBits;
    }

    /** Returns an observable, read-only view of B's fixed-width bits. */
    public ReadOnlyStringProperty bBitsProperty() {
        return bBitsState.getReadOnlyProperty();
    }

    /** Returns the observable value for one input bit position. Bit zero is least significant. */
    public ReadOnlyStringProperty inputBitProperty(Operand operand, int bit) {
        checkBit(bit);
        return (operand == Operand.A ? aBitStates : bBitStates)[bit].getReadOnlyProperty();
    }

    /** Returns the selected arithmetic operator. */
    public String operator() {
        return operator;
    }

    /** Returns the currently selected operator as an observable value. */
    public ReadOnlyStringProperty operatorProperty() {
        return operatorState.getReadOnlyProperty();
    }

    /** Returns the current number interpretation. */
    public Mode mode() {
        return mode;
    }

    /** Returns the current number interpretation as an observable value. */
    public ReadOnlyObjectProperty<Mode> modeProperty() {
        return modeState.getReadOnlyProperty();
    }

    /** Returns A's decimal equivalent under the selected mode. */
    public int decimalA() {
        return decimalValue(aBits);
    }

    /** Returns A's observable decimal equivalent. */
    public ReadOnlyIntegerProperty decimalAProperty() {
        return decimalAState.getReadOnlyProperty();
    }

    /** Returns B's decimal equivalent under the selected mode. */
    public int decimalB() {
        return decimalValue(bBits);
    }

    /** Returns B's observable decimal equivalent. */
    public ReadOnlyIntegerProperty decimalBProperty() {
        return decimalBState.getReadOnlyProperty();
    }

    /** Sets an input word, padding shorter binary strings with leading zeros. */
    public void setInputBits(Operand operand, String bits) {
        Objects.requireNonNull(operand, "operand");
        String fixedWidth = BitWord.fromBinary(bits).toFixedWidthBinary();
        if (operand == Operand.A) {
            aBits = fixedWidth;
            aBitsState.set(fixedWidth);
        } else {
            bBits = fixedWidth;
            bBitsState.set(fixedWidth);
        }
        refreshInputProperties(operand);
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
        focusBit(operand, bit);
    }

    /** Marks an input bit as the target of the next binary key. */
    public void focusBit(Operand operand, int bit) {
        Objects.requireNonNull(operand, "operand");
        checkBit(bit);
        focusedOperand = operand;
        focusedBit = bit;
    }

    /** Clears the keyboard target when focus leaves an input bit. */
    public void clearFocusedBit() {
        focusedOperand = null;
        focusedBit = -1;
    }

    /** Selects a supported operator. */
    public void setOperator(String operator) {
        Objects.requireNonNull(operator, "operator");
        if (!operator.matches("[+\\-*/%]")) {
            throw new IllegalArgumentException("Unsupported operator: " + operator);
        }
        this.operator = operator;
        operatorState.set(operator);
        invalidateResult();
    }

    /** Changes number interpretation and refreshes any previously computed state. */
    public void setMode(Mode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
        modeState.set(mode);
        decimalAState.set(decimalValue(aBits));
        decimalBState.set(decimalValue(bBits));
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
            updateResultProperties();
        } catch (ArithmeticException exception) {
            errorMessage = exception.getMessage();
            errorMessageState.set(errorMessage);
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

    /** Returns the trimmed 16-bit result, without carry or fractional cells. */
    public String resultBits() {
        return result == null ? "" : result.result().toBinaryString();
    }

    /** Returns the addition carry cell, blank for other operations or before computation. */
    public String carryCellText() {
        return result == null || !"+".equals(operator) ? "" : result.carryCell() ? "1" : "0";
    }

    /** Returns the division's two fractional bits, or blank when not dividing. */
    public String fractionalBits() {
        return result == null || !"/".equals(operator)
                ? ""
                : result.divisionDetails().orElseThrow().fractionalBits();
    }

    /** Returns an observable result bit value. Bit zero is least significant. */
    public ReadOnlyStringProperty resultBitProperty(int bit) {
        checkBit(bit);
        return resultBitStates[bit].getReadOnlyProperty();
    }

    /** Returns the observable trimmed result string. */
    public ReadOnlyStringProperty resultBitsProperty() {
        return resultBitsState.getReadOnlyProperty();
    }

    /** Returns the observable carry cell text. */
    public ReadOnlyStringProperty carryCellTextProperty() {
        return carryCellState.getReadOnlyProperty();
    }

    /** Returns the observable fractional result cells. */
    public ReadOnlyStringProperty fractionalBitsProperty() {
        return fractionalBitsState.getReadOnlyProperty();
    }

    /** Returns an observable fractional result cell, indexed left to right from zero to one. */
    public ReadOnlyStringProperty fractionalBitProperty(int index) {
        if (index < 0 || index >= fractionalBitStates.length) {
            throw new IndexOutOfBoundsException("Fractional bit index must be zero or one.");
        }
        return fractionalBitStates[index].getReadOnlyProperty();
    }

    /** Returns the observable formatted result, or null when there is none. */
    public ReadOnlyStringProperty resultTextProperty() {
        return resultTextState.getReadOnlyProperty();
    }

    /** Returns the computed flags, or {@code null} when no result is available. */
    public Flags flags() {
        return result == null ? null : result.flags();
    }

    /** Returns the observable flags from the most recent successful computation. */
    public ReadOnlyObjectProperty<Flags> flagsProperty() {
        return flagsState.getReadOnlyProperty();
    }

    /** Returns the current gate trace, if the last calculation succeeded. */
    public Optional<Trace> trace() {
        return result == null ? Optional.empty() : Optional.of(result.trace());
    }

    /** Returns the current arithmetic error message, if any. */
    public String errorMessage() {
        return errorMessage;
    }

    /** Returns the observable arithmetic error message. */
    public ReadOnlyStringProperty errorMessageProperty() {
        return errorMessageState.getReadOnlyProperty();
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
        aBitsState.set(ZERO_INPUT);
        bBitsState.set(ZERO_INPUT);
        refreshInputProperties(Operand.A);
        refreshInputProperties(Operand.B);
        clearFocusedBit();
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
        errorMessageState.set(null);
        resultBitsState.set("");
        carryCellState.set("");
        fractionalBitsState.set("");
        resultTextState.set(null);
        flagsState.set(null);
        for (ReadOnlyStringWrapper bitState : resultBitStates) {
            bitState.set("");
        }
        for (ReadOnlyStringWrapper bitState : fractionalBitStates) {
            bitState.set("");
        }
    }

    private void updateResultProperties() {
        String bits = resultBits();
        resultBitsState.set(bits);
        carryCellState.set(carryCellText());
        String fractionalBits = fractionalBits();
        fractionalBitsState.set(fractionalBits);
        for (int index = 0; index < fractionalBitStates.length; index++) {
            fractionalBitStates[index].set(fractionalBits.length() > index
                    ? fractionalBits.substring(index, index + 1)
                    : "");
        }
        resultTextState.set(resultText());
        flagsState.set(result.flags());
        for (int bit = 0; bit < BitWord.WIDTH; bit++) {
            int index = bits.length() - 1 - bit;
            resultBitStates[bit].set(index < 0 ? "" : bits.substring(index, index + 1));
        }
    }

    private void refreshInputProperties(Operand operand) {
        String bits = inputBits(operand);
        ReadOnlyStringWrapper[] bitStates = operand == Operand.A ? aBitStates : bBitStates;
        for (int bit = 0; bit < BitWord.WIDTH; bit++) {
            bitStates[bit].set(bits.substring(BitWord.WIDTH - 1 - bit, BitWord.WIDTH - bit));
        }
        if (operand == Operand.A) {
            decimalAState.set(decimalValue(bits));
        } else {
            decimalBState.set(decimalValue(bits));
        }
    }

    private static ReadOnlyStringWrapper[] bitStates() {
        ReadOnlyStringWrapper[] states = new ReadOnlyStringWrapper[BitWord.WIDTH];
        for (int bit = 0; bit < states.length; bit++) {
            states[bit] = new ReadOnlyStringWrapper();
        }
        return states;
    }

    private void checkBit(int bit) {
        if (bit < 0 || bit >= BitWord.WIDTH) {
            throw new IndexOutOfBoundsException("Bit position must be between 0 and 15.");
        }
    }
}
