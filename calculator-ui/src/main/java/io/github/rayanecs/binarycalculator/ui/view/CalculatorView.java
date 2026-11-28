package io.github.rayanecs.binarycalculator.ui.view;

import io.github.rayanecs.binarycalculator.core.alu.BitWord;
import io.github.rayanecs.binarycalculator.core.alu.Flags;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel.Operand;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.binding.StringBinding;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.Scene;
import javafx.css.PseudoClass;

/** Presents calculator input and result cells using the headless view-models. */
public final class CalculatorView extends BorderPane {
    private static final String[] OPERATORS = {"+", "-", "*", "/", "%"};
    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");

    private final CalculatorViewModel calculator;
    private final SettingsViewModel settings;
    private final Runnable computeAction;
    private final Runnable openSettingsAction;
    private Button firstInputBit;

    /** Creates the main view and binds its display to calculator and settings state. */
    public CalculatorView(
            CalculatorViewModel calculator,
            SettingsViewModel settings,
            Runnable computeAction,
            Runnable openSettingsAction) {
        this.calculator = Objects.requireNonNull(calculator, "calculator");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.computeAction = Objects.requireNonNull(computeAction, "computeAction");
        this.openSettingsAction = Objects.requireNonNull(openSettingsAction, "openSettingsAction");
        getStyleClass().add("calculator-root");
        setPadding(new Insets(28, 40, 24, 40));
        setTop(createHeader());

        ScrollPane content = new ScrollPane(createWorkspace());
        content.setFitToWidth(true);
        content.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        content.getStyleClass().add("workspace-scroll");
        setCenter(content);
        setBottom(createActions());
        bindTheme();
    }

    /** Loads the two CSS layers used by the selected theme. */
    public void applyTheme(Scene scene) {
        scene.getStylesheets().setAll(
                getClass().getResource("calculator.css").toExternalForm(),
                getClass().getResource(settings.theme() == Theme.LIGHT ? "light.css" : "dark.css")
                        .toExternalForm());
    }

    private Node createHeader() {
        Label mark = new Label("BC");
        mark.getStyleClass().add("brand-mark");
        Label title = new Label("Binary Calculator");
        title.getStyleClass().add("app-title");
        Label subtitle = new Label("LOGIC LAB     /     16-BIT ARITHMETIC");
        subtitle.getStyleClass().add("eyebrow");
        VBox identity = new VBox(5, title, subtitle);
        HBox brand = new HBox(14, mark, identity);
        brand.setAlignment(Pos.CENTER_LEFT);

        Button settingsButton = new Button("⚙  Settings");
        settingsButton.getStyleClass().add("icon-button");
        settingsButton.setAccessibleText("Open calculator settings");
        settingsButton.setOnAction(event -> openSettingsAction.run());

        Label preferences = new Label();
        preferences.getStyleClass().add("settings-summary");
        preferences.textProperty().bind(Bindings.createStringBinding(
                () -> (calculator.modeProperty().get() == Mode.SIGNED ? "SIGNED" : "UNSIGNED")
                        + (settings.soundEnabledProperty().get() ? "  ·  SOUND ON" : "  ·  MUTED"),
                calculator.modeProperty(), settings.soundEnabledProperty()));
        preferences.accessibleTextProperty().bind(Bindings.createStringBinding(
                () -> "Current preferences: " + preferences.getText(),
                preferences.textProperty()));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox controls = new HBox(10, preferences, settingsButton);
        controls.setAlignment(Pos.CENTER_RIGHT);
        HBox header = new HBox(18, brand, spacer, controls);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("app-header");
        header.setPadding(new Insets(0, 0, 26, 0));
        return header;
    }

    private Node createWorkspace() {
        Label sectionTitle = new Label("Binary operation");
        sectionTitle.getStyleClass().add("section-title");
        Label sectionNote = new Label("Select an operator, then set each input bit");
        sectionNote.getStyleClass().add("section-note");
        VBox sectionHeading = new VBox(5, sectionTitle, sectionNote);

        HBox operationCard = createOperationCard();
        HBox.setHgrow(operationCard, Priority.ALWAYS);

        Label hint = new Label("BITS 15 TO 0  ·  TAB TO FOCUS  ·  0/1 SET A BIT  ·  ENTER COMPUTES");
        hint.getStyleClass().add("footnote");

        Label error = new Label();
        error.getStyleClass().add("error-message");
        error.textProperty().bind(calculator.errorMessageProperty());
        error.visibleProperty().bind(calculator.errorMessageProperty().isNotNull());
        error.managedProperty().bind(error.visibleProperty());

        VBox workspace = new VBox(18, sectionHeading, operationCard, hint, error);
        workspace.getStyleClass().add("workspace");
        workspace.setPadding(new Insets(22, 0, 24, 0));
        return workspace;
    }

    private HBox createOperationCard() {
        Label operatorTitle = new Label("OPERATOR");
        operatorTitle.getStyleClass().add("column-caption");
        VBox operatorColumn = new VBox(10, operatorTitle);
        for (String operator : OPERATORS) {
            Button button = new Button(operatorSymbol(operator));
            button.getStyleClass().add("operator-button");
            button.setAccessibleText("Select " + operatorName(operator));
            button.pseudoClassStateChanged(SELECTED, calculator.operator().equals(operator));
            calculator.operatorProperty().addListener((observable, previous, current) ->
                    button.pseudoClassStateChanged(SELECTED, current.equals(operator)));
            button.setOnAction(event -> calculator.setOperator(operator));
            operatorColumn.getChildren().add(button);
        }
        operatorColumn.setAlignment(Pos.TOP_CENTER);

        VBox rows = new VBox(18);
        rows.getStyleClass().add("operation-rows");
        rows.getChildren().addAll(createPositionRow(), createInputRow(Operand.A), createInputRow(Operand.B));
        Separator rule = new Separator();
        rule.getStyleClass().add("result-rule");
        rows.getChildren().addAll(rule, createResultRow());
        rows.getChildren().add(createFlagsBar());
        HBox card = new HBox(28, operatorColumn, rows);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("operation-card");
        return card;
    }

    private HBox createPositionRow() {
        Label markSpace = fixedLabel("", 28, "row-symbol");
        Label nameSpace = fixedLabel("", 28, "row-name");
        Label carrySpace = fixedLabel("", 42, "carry-space");
        HBox positions = createGroups(bit -> {
            Label position = new Label(Integer.toString(bit));
            position.getStyleClass().add("bit-position");
            position.setMaxWidth(Double.MAX_VALUE);
            position.setAlignment(Pos.CENTER);
            HBox.setHgrow(position, Priority.ALWAYS);
            return position;
        });
        Label decimalHeader = new Label("DECIMAL");
        decimalHeader.getStyleClass().add("column-caption");
        decimalHeader.setPrefWidth(84);
        decimalHeader.setAlignment(Pos.CENTER_RIGHT);
        Label fractionSpace = fixedLabel("", 84, "fraction-space");
        HBox row = new HBox(8, markSpace, nameSpace, carrySpace, positions, fractionSpace, decimalHeader);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(positions, Priority.ALWAYS);
        return row;
    }

    private HBox createInputRow(Operand operand) {
        Label marker = fixedLabel("", 28, "row-symbol");
        if (operand == Operand.B) {
            marker.textProperty().bind(operatorSymbolProperty());
        }
        Label name = fixedLabel(operand.name(), 28, "row-name");
        HBox bits = createGroups(bit -> {
            Button cell = new Button();
            cell.getStyleClass().add("bit-cell");
            ReadOnlyStringProperty bitValue = calculator.inputBitProperty(operand, bit);
            cell.textProperty().bind(bitValue);
            cell.pseudoClassStateChanged(SELECTED, "1".equals(bitValue.get()));
            bitValue.addListener((observable, previous, current) ->
                    cell.pseudoClassStateChanged(SELECTED, "1".equals(current)));
            cell.setAccessibleText(operand + " bit " + bit);
            cell.setAccessibleHelp("Press 0 or 1 to set this focused bit.");
            cell.setFocusTraversable(true);
            cell.focusedProperty().addListener((observable, previous, focused) -> {
                if (focused) {
                    calculator.focusBit(operand, bit);
                } else {
                    calculator.clearFocusedBit();
                }
            });
            cell.setOnAction(event -> calculator.clickBit(operand, bit));
            if (operand == Operand.A && bit == BitWord.WIDTH - 1) {
                firstInputBit = cell;
            }
            cell.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(cell, Priority.ALWAYS);
            return cell;
        });
        Label decimal = new Label();
        decimal.getStyleClass().add("decimal-value");
        decimal.setPrefWidth(84);
        decimal.setAlignment(Pos.CENTER_RIGHT);
        ReadOnlyIntegerProperty decimalValue = operand == Operand.A
                ? calculator.decimalAProperty()
                : calculator.decimalBProperty();
        decimal.textProperty().bind(Bindings.concat("= ", decimalValue.asString()));
        Label fractionSpace = fixedLabel("", 84, "fraction-space");
        HBox row = new HBox(8, marker, name, fixedLabel("", 42, "carry-space"), bits, fractionSpace, decimal);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(bits, Priority.ALWAYS);
        row.getStyleClass().add(operand == Operand.B ? "operand-row second-operand" : "operand-row");
        return row;
    }

    private HBox createResultRow() {
        Label equals = fixedLabel("=", 28, "row-symbol result-symbol");
        Label name = fixedLabel("R", 28, "row-name");
        VBox carry = new VBox(1, new Label("C"), new Label());
        carry.getStyleClass().add("carry-cell");
        carry.setAlignment(Pos.CENTER);
        Label carryValue = (Label) carry.getChildren().get(1);
        carryValue.textProperty().bind(calculator.carryCellTextProperty());

        HBox resultBits = createGroups(bit -> {
            Label cell = new Label();
            cell.getStyleClass().add("result-bit-cell");
            cell.textProperty().bind(calculator.resultBitProperty(bit));
            cell.setMaxWidth(Double.MAX_VALUE);
            cell.setAlignment(Pos.CENTER);
            HBox.setHgrow(cell, Priority.ALWAYS);
            return cell;
        });
        HBox fractions = new HBox(5);
        fractions.setAlignment(Pos.CENTER_LEFT);
        Label point = new Label(".");
        point.getStyleClass().add("fraction-point");
        fractions.getChildren().add(point);
        for (int index = 0; index < 2; index++) {
            Label cell = new Label();
            cell.getStyleClass().add("fraction-cell");
            cell.textProperty().bind(calculator.fractionalBitProperty(index));
            fractions.getChildren().add(cell);
        }
        fractions.setMinWidth(84);
        fractions.setPrefWidth(84);
        fractions.setMaxWidth(84);
        fractions.visibleProperty().bind(calculator.fractionalBitsProperty().isNotEmpty());
        Label decimalSpace = fixedLabel("", 84, "decimal-space");
        HBox row = new HBox(8, equals, name, carry, resultBits, fractions, decimalSpace);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(resultBits, Priority.ALWAYS);
        row.getStyleClass().add("result-row");
        return row;
    }

    private HBox createFlagsBar() {
        Label title = new Label("FLAGS");
        title.getStyleClass().add("column-caption");
        HBox flags = new HBox(8, title);
        flags.setAlignment(Pos.CENTER_LEFT);
        flags.getStyleClass().add("flags-bar");
        for (String flag : List.of("C", "V", "Z", "N")) {
            Label name = new Label(flag);
            name.getStyleClass().add("flag-name");
            name.setAccessibleText(flag + " flag: " + flagMeaning(flag));
            Label value = new Label("—");
            value.getStyleClass().add("flag-value");
            value.textProperty().bind(Bindings.createStringBinding(
                    () -> flagText(calculator.flagsProperty().get(), flag, calculator.modeProperty().get()),
                    calculator.flagsProperty(),
                    calculator.modeProperty()));
            value.accessibleTextProperty().bind(Bindings.createStringBinding(
                    () -> name.getAccessibleText() + " " + value.getText(),
                    value.textProperty()));
            VBox chip = new VBox(3, name, value);
            chip.getStyleClass().add("flag-chip");
            chip.setAlignment(Pos.CENTER);
            flags.getChildren().add(chip);
        }
        return flags;
    }

    private Node createActions() {
        Button clear = new Button("Clear");
        clear.getStyleClass().add("secondary-button");
        clear.setOnAction(event -> calculator.clear());

        Button copy = new Button("Copy result");
        copy.getStyleClass().add("secondary-button");
        copy.disableProperty().bind(calculator.resultTextProperty().isNull());
        copy.setOnAction(event -> calculator.copyResult());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button compute = new Button("Compute   ↵");
        compute.getStyleClass().add("primary-button");
        compute.setAccessibleText("Compute the selected binary operation. Press Enter.");
        compute.setDefaultButton(true);
        compute.setOnAction(event -> computeAction.run());

        HBox actions = new HBox(12, clear, copy, spacer, compute);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.getStyleClass().add("action-bar");
        actions.setPadding(new Insets(20, 0, 0, 0));
        return actions;
    }

    private HBox createGroups(BitCellFactory cellFactory) {
        List<Node> groups = new ArrayList<>();
        for (int group = 0; group < 4; group++) {
            HBox cells = new HBox(4);
            for (int offset = 0; offset < 4; offset++) {
                int position = BitWord.WIDTH - 1 - group * 4 - offset;
                cells.getChildren().add(cellFactory.create(position));
            }
            cells.setAlignment(Pos.CENTER);
            cells.getStyleClass().add("bit-group");
            HBox.setHgrow(cells, Priority.ALWAYS);
            groups.add(cells);
        }
        HBox row = new HBox(10, groups.toArray(Node[]::new));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Label fixedLabel(String text, double width, String... classes) {
        Label label = new Label(text);
        label.setMinWidth(width);
        label.setPrefWidth(width);
        label.setMaxWidth(width);
        label.setAlignment(Pos.CENTER);
        label.getStyleClass().addAll(classes);
        return label;
    }

    private StringBinding operatorSymbolProperty() {
        return Bindings.createStringBinding(
                () -> operatorSymbol(calculator.operatorProperty().get()), calculator.operatorProperty());
    }

    private void bindTheme() {
        settings.themeProperty().addListener((observable, previous, current) -> {
            if (getScene() != null) {
                applyTheme(getScene());
            }
        });
    }

    /** Focuses the first operand cell in the keyboard traversal order. */
    public void focusFirstInputBit() {
        if (firstInputBit != null) {
            firstInputBit.requestFocus();
        }
    }

    private static String operatorSymbol(String operator) {
        return switch (operator) {
            case "-" -> "−";
            case "*" -> "×";
            case "/" -> "÷";
            default -> operator;
        };
    }

    private static String operatorName(String operator) {
        return switch (operator) {
            case "+" -> "addition";
            case "-" -> "subtraction";
            case "*" -> "multiplication";
            case "/" -> "division";
            default -> "modulo";
        };
    }

    private static String flagText(Flags flags, String name, Mode mode) {
        if (flags == null || ("N".equals(name) && mode == Mode.UNSIGNED)) {
            return "—";
        }
        boolean value = switch (name) {
            case "C" -> flags.carry();
            case "V" -> flags.overflow();
            case "Z" -> flags.zero();
            default -> flags.negative();
        };
        return value ? "1" : "0";
    }

    private static String flagMeaning(String flag) {
        return switch (flag) {
            case "C" -> "carry, or no borrow after subtraction";
            case "V" -> "overflow";
            case "Z" -> "zero result";
            default -> "negative result";
        };
    }

    @FunctionalInterface
    private interface BitCellFactory {
        Node create(int bitPosition);
    }
}
