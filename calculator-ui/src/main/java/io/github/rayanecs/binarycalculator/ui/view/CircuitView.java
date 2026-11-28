package io.github.rayanecs.binarycalculator.ui.view;

import io.github.rayanecs.binarycalculator.core.alu.BitWord;
import io.github.rayanecs.binarycalculator.core.alu.Flags;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
import io.github.rayanecs.binarycalculator.core.trace.NarrationEntry;
import io.github.rayanecs.binarycalculator.core.trace.TraceEvent;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorSessionViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.PlaybackViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel.Theme;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.css.PseudoClass;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

/** Replays a gate trace as a scalable, labelled circuit schematic. */
public final class CircuitView extends BorderPane {
    private static final double BASE_TICK_MILLIS = 220;
    private static final Color INPUT = Color.web("#45D6E8");
    private static final Color CARRY = Color.web("#FFB454");
    private static final Color RESULT = Color.web("#77F2B2");
    private static final Color ERROR = Color.web("#FF6E78");
    private static final Color ACCENT = Color.web("#9297FF");
    private static final Color DIM = Color.web("#64748B");
    private static final PseudoClass LIT = PseudoClass.getPseudoClass("lit");
    private static final PseudoClass CARRY_FLAG = PseudoClass.getPseudoClass("carry-flag");
    private static final PseudoClass OVERFLOW = PseudoClass.getPseudoClass("overflow");

    private final CalculatorViewModel calculator;
    private final PlaybackViewModel playback;
    private final SettingsViewModel settings;
    private final CalculatorSessionViewModel session;
    private final Runnable openSettingsAction;
    private final Canvas canvas = new Canvas();
    private final Button backButton = new Button("‹  Back to calculator");
    private final Timeline clock;
    private final Label phase = new Label();
    private final Label narration = new Label();
    private final Label tickLabel = new Label();

    /** Creates the circuit screen and binds it to the current trace and playback state. */
    public CircuitView(
            CalculatorViewModel calculator,
            PlaybackViewModel playback,
            SettingsViewModel settings,
            CalculatorSessionViewModel session,
            Runnable openSettingsAction) {
        this.calculator = Objects.requireNonNull(calculator, "calculator");
        this.playback = Objects.requireNonNull(playback, "playback");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.session = Objects.requireNonNull(session, "session");
        this.openSettingsAction = Objects.requireNonNull(openSettingsAction, "openSettingsAction");
        getStyleClass().add("circuit-root");
        setPadding(new Insets(26, 34, 22, 34));
        setTop(createHeader());
        setCenter(createCircuitBody());
        setBottom(createPlaybackBar());

        canvas.widthProperty().addListener(observable -> drawCircuit());
        canvas.heightProperty().addListener(observable -> drawCircuit());
        playback.currentTickProperty().addListener((observable, previous, current) -> drawCircuit());
        playback.traceProperty().addListener((observable, previous, current) -> drawCircuit());
        calculator.operatorProperty().addListener((observable, previous, current) -> drawCircuit());
        settings.themeProperty().addListener((observable, previous, current) -> {
            drawCircuit();
            if (getScene() != null) {
                applyTheme(getScene());
            }
        });
        clock = new Timeline(new KeyFrame(Duration.millis(BASE_TICK_MILLIS), event -> playback.advance()));
        clock.setCycleCount(Animation.INDEFINITE);
        clock.rateProperty().bind(playback.speedProperty());
        playback.playingProperty().addListener((observable, previous, playing) -> {
            if (playing) {
                clock.play();
            } else {
                clock.pause();
            }
        });
        if (playback.isPlaying()) {
            clock.play();
        }
        drawCircuit();
        canvas.setAccessibleRole(AccessibleRole.IMAGE_VIEW);
        canvas.accessibleTextProperty().bind(Bindings.createStringBinding(
                () -> "Circuit diagram for " + operationName(calculator.operatorProperty().get()) + ". Inputs A "
                        + calculator.aBitsProperty().get() + ", B " + calculator.bBitsProperty().get() + ". Result "
                        + Objects.requireNonNullElse(calculator.resultTextProperty().get(), "not available")
                        + ". Flags C "
                        + flagValue(calculator.flagsProperty().get(), "C", calculator.modeProperty().get()) + ", V "
                        + flagValue(calculator.flagsProperty().get(), "V", calculator.modeProperty().get()) + ", Z "
                        + flagValue(calculator.flagsProperty().get(), "Z", calculator.modeProperty().get()) + ", N "
                        + flagValue(calculator.flagsProperty().get(), "N", calculator.modeProperty().get()) + ". Tick "
                        + playback.currentTickProperty().get() + " of " + playback.finalTick() + ". "
                        + playback.currentNarration().map(NarrationEntry::text).orElse("Trace ready."),
                calculator.operatorProperty(), calculator.aBitsProperty(), calculator.bBitsProperty(),
                calculator.resultTextProperty(), calculator.flagsProperty(), calculator.modeProperty(),
                playback.currentTickProperty(), playback.traceProperty(), playback.currentNarrationProperty()));
    }

    /** Loads shared and circuit-specific stylesheets for the selected theme. */
    public void applyTheme(Scene scene) {
        scene.getStylesheets().setAll(
                getClass().getResource("calculator.css").toExternalForm(),
                getClass().getResource("circuit.css").toExternalForm(),
                getClass().getResource(settings.theme() == Theme.LIGHT ? "light.css" : "dark.css")
                        .toExternalForm());
    }

    /** Focuses the return control when the circuit screen opens. */
    public void focusReturnButton() {
        backButton.requestFocus();
    }

    private HBox createHeader() {
        backButton.getStyleClass().add("secondary-button");
        backButton.setAccessibleText("Back to calculator");
        backButton.setOnAction(event -> session.backToCalculator());
        Button settingsButton = new Button("⚙  Settings");
        settingsButton.getStyleClass().add("icon-button");
        settingsButton.setAccessibleText("Open calculator settings");
        settingsButton.setOnAction(event -> openSettingsAction.run());

        Label title = new Label("Inside the computer");
        title.getStyleClass().add("app-title");
        Label subtitle = new Label("TRACE REPLAY   /   " + operationName(calculator.operator()));
        subtitle.getStyleClass().add("eyebrow");
        calculator.operatorProperty().addListener((observable, previous, current) ->
                subtitle.setText("TRACE REPLAY   /   " + operationName(current)));
        VBox heading = new VBox(4, title, subtitle);

        Label result = new Label();
        result.getStyleClass().add("circuit-result");
        result.textProperty().bind(Bindings.createStringBinding(
                () -> Objects.requireNonNullElse(calculator.resultTextProperty().get(), "—"),
                calculator.resultTextProperty()));
        VBox resultCard = new VBox(3, new Label("RESULT"), result);
        resultCard.getStyleClass().add("circuit-result-card");
        resultCard.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox flags = createFlags();
        HBox header = new HBox(12, backButton, heading, spacer, settingsButton, resultCard, flags);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("circuit-header");
        header.setPadding(new Insets(0, 0, 22, 0));
        return header;
    }

    private HBox createFlags() {
        HBox flags = new HBox(6);
        for (String name : List.of("C", "V", "Z", "N")) {
            Label value = new Label();
            value.getStyleClass().add("circuit-flag-value");
            Label nameLabel = new Label(name);
            nameLabel.setAccessibleText(switch (name) {
                case "C" -> "Carry flag";
                case "V" -> "Overflow flag";
                case "Z" -> "Zero flag";
                default -> "Negative flag";
            });
            value.textProperty().addListener((observable, previous, current) -> {
                value.pseudoClassStateChanged(LIT, "1".equals(current));
                value.pseudoClassStateChanged(CARRY_FLAG, "C".equals(name));
                value.pseudoClassStateChanged(OVERFLOW, "V".equals(name));
            });
            value.textProperty().bind(Bindings.createStringBinding(
                    () -> flagValue(calculator.flagsProperty().get(), name, calculator.modeProperty().get()),
                    calculator.flagsProperty(), calculator.modeProperty()));
            value.accessibleTextProperty().bind(Bindings.createStringBinding(
                    () -> nameLabel.getAccessibleText() + " " + value.getText(), value.textProperty()));
            VBox flag = new VBox(3, nameLabel, value);
            flag.getStyleClass().add("circuit-flag");
            flag.setAlignment(Pos.CENTER);
            flags.getChildren().add(flag);
        }
        return flags;
    }

    private HBox createCircuitBody() {
        StackPane canvasCard = new StackPane(canvas);
        canvasCard.getStyleClass().add("circuit-canvas-card");
        canvas.widthProperty().bind(canvasCard.widthProperty());
        canvas.heightProperty().bind(canvasCard.heightProperty());
        HBox.setHgrow(canvasCard, Priority.ALWAYS);

        Label narrationHeading = new Label("TRACE NARRATION");
        narrationHeading.getStyleClass().add("column-caption");
        phase.getStyleClass().add("phase-chip");
        phase.textProperty().bind(Bindings.createStringBinding(
                () -> playback.currentNarration().map(entry -> entry.phase().name()).orElse("LOAD"),
                playback.currentNarrationProperty()));
        narration.setWrapText(true);
        narration.getStyleClass().add("narration-text");
        narration.textProperty().bind(Bindings.createStringBinding(
                () -> playback.currentNarration().map(NarrationEntry::text).orElse("Waiting for the first trace event."),
                playback.currentNarrationProperty()));
        tickLabel.getStyleClass().add("tick-label");
        tickLabel.textProperty().bind(Bindings.createStringBinding(
                () -> String.format(Locale.ROOT, "TICK %02d  /  %02d", playback.currentTickProperty().get(), playback.finalTick()),
                playback.currentTickProperty(), playback.traceProperty()));

        VBox legend = new VBox(9,
                legendEntry(INPUT, "INPUT SIGNAL"),
                legendEntry(CARRY, "CARRY PATH"),
                legendEntry(RESULT, "RESULT WIRE"),
                legendEntry(ERROR, "ERROR"));
        VBox narrationPanel = new VBox(16, narrationHeading, phase, narration, tickLabel, new Region(), legend);
        narrationPanel.setPrefWidth(276);
        narrationPanel.setMinWidth(240);
        narrationPanel.getStyleClass().add("narration-panel");
        VBox.setVgrow(narrationPanel.getChildren().get(4), Priority.ALWAYS);

        HBox body = new HBox(16, canvasCard, narrationPanel);
        body.setAlignment(Pos.CENTER);
        body.setPadding(new Insets(18, 0, 18, 0));
        return body;
    }

    private HBox legendEntry(Color color, String label) {
        Region swatch = new Region();
        swatch.getStyleClass().add("signal-swatch");
        swatch.setStyle("-fx-background-color: " + toCss(color) + ";");
        Label text = new Label(label);
        text.getStyleClass().add("legend-label");
        return new HBox(8, swatch, text);
    }

    private HBox createPlaybackBar() {
        Button restart = new Button("↺");
        restart.setAccessibleText("Restart playback");
        restart.getStyleClass().add("playback-button");
        restart.setOnAction(event -> playback.restart());

        Button back = new Button("‹");
        back.setAccessibleText("Step backward");
        back.getStyleClass().add("playback-button");
        back.setOnAction(event -> playback.stepBack());

        Button playPause = new Button();
        playPause.getStyleClass().add("playback-primary-button");
        playPause.textProperty().bind(Bindings.createStringBinding(
                () -> playback.playingProperty().get() ? "Ⅱ  Pause" : "▶  Play",
                playback.playingProperty()));
        playPause.accessibleTextProperty().bind(Bindings.createStringBinding(
                () -> playback.playingProperty().get() ? "Pause playback" : "Play playback",
                playback.playingProperty()));
        playPause.setOnAction(event -> {
            if (playback.isPlaying()) {
                playback.pause();
            } else {
                playback.play();
            }
        });

        Button forward = new Button("›");
        forward.setAccessibleText("Step forward");
        forward.getStyleClass().add("playback-button");
        forward.setOnAction(event -> playback.stepForward());

        Slider speed = new Slider(0.5, 4.0, settings.animationSpeed());
        speed.setShowTickMarks(true);
        speed.setMajorTickUnit(1.0);
        speed.setBlockIncrement(0.25);
        speed.setAccessibleText("Playback speed");
        speed.setAccessibleHelp("Adjust playback between half speed and four times speed.");
        speed.getStyleClass().add("speed-slider");
        speed.valueProperty().addListener((observable, previous, current) ->
                settings.setAnimationSpeed(current.doubleValue()));
        playback.speedProperty().addListener((observable, previous, current) -> {
            if (Math.abs(speed.getValue() - current.doubleValue()) > 0.001) {
                speed.setValue(current.doubleValue());
            }
        });

        Label speedValue = new Label();
        speedValue.getStyleClass().add("speed-value");
        speedValue.textProperty().bind(Bindings.createStringBinding(
                () -> String.format(Locale.ROOT, "%.1f×", playback.speedProperty().get()), playback.speedProperty()));
        VBox speedControl = new VBox(5, new Label("PLAYBACK SPEED"), new HBox(10, speed, speedValue));
        speedControl.getStyleClass().add("speed-control");
        HBox.setHgrow(speed, Priority.ALWAYS);
        HBox controls = new HBox(9, restart, back, playPause, forward, speedControl);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.getStyleClass().add("playback-bar");
        controls.setPadding(new Insets(16, 0, 0, 0));
        return controls;
    }

    private void drawCircuit() {
        double width = canvas.getWidth();
        double height = canvas.getHeight();
        if (width < 180 || height < 160) {
            return;
        }
        GraphicsContext graphics = canvas.getGraphicsContext2D();
        Palette palette = Palette.forTheme(settings.theme());
        graphics.setFill(palette.background());
        graphics.fillRect(0, 0, width, height);
        graphics.setFont(Font.font("Monospaced", FontWeight.BOLD, 10));
        graphics.setTextAlign(TextAlignment.LEFT);
        graphics.setFill(palette.text());
        graphics.fillText("16-BIT GATE NETWORK", 22, 24);
        graphics.setFill(palette.muted());
        graphics.fillText("LIVE SIGNALS  ·  TICK " + playback.currentTick(), width - 152, 24);

        Map<String, Boolean> wires = playback.wireValuesAtCurrentTick();
        Set<String> activeEvents = playback.eventsAtCurrentTick().stream()
                .map(TraceEvent::id)
                .collect(Collectors.toSet());
        String operator = calculator.operator();
        if ("+".equals(operator) || "-".equals(operator)) {
            drawAdder(graphics, width, height, palette, wires, activeEvents, "-".equals(operator));
        } else if ("*".equals(operator)) {
            drawMultiplier(graphics, width, height, palette, wires, activeEvents);
        } else {
            drawDivider(graphics, width, height, palette, wires);
        }
    }

    private void drawAdder(
            GraphicsContext graphics,
            double width,
            double height,
            Palette palette,
            Map<String, Boolean> wires,
            Set<String> activeEvents,
            boolean subtraction) {
        double margin = 28;
        double slot = (width - margin * 2) / BitWord.WIDTH;
        double gateWidth = Math.min(42, slot - 4);
        double gateHeight = 44;
        double gateY = subtraction ? 183 : 154;
        double carryY = gateY + gateHeight + 10;
        double resultY = carryY + 30;

        graphics.setFill(palette.muted());
        graphics.fillText(subtraction ? "NOT(B)  →  RIPPLE-CARRY ADDER" : "RIPPLE-CARRY ADDER  ·  16 FULL-ADDER CELLS", margin, 48);
        graphics.setFill(INPUT);
        graphics.fillText("A", 7, 82);
        graphics.fillText("B", 7, 109);
        graphics.setFill(CARRY);
        graphics.fillText("CARRY", 7, carryY + 4);
        graphics.setFill(RESULT);
        graphics.fillText("SUM", 7, resultY + 5);

        for (int column = 0; column < BitWord.WIDTH; column++) {
            int bit = BitWord.WIDTH - 1 - column;
            double center = margin + (column + 0.5) * slot;
            graphics.setTextAlign(TextAlignment.CENTER);
            graphics.setFill(palette.muted());
            graphics.fillText(Integer.toString(bit), center, 66);
            drawSignal(graphics, wires, "a[" + bit + "]", center, 84, palette);
            String bWire = subtraction ? "not-b[" + bit + "]" : "b[" + bit + "]";
            if (subtraction) {
                drawGateSymbol(graphics, TraceEvent.GateType.NOT, center - 11, 130, 22, 17,
                        wireColor(bWire, wires, palette), activeEvents.contains("invert-b[" + bit + "]"));
                drawSignal(graphics, wires, "b[" + bit + "]", center, 111, palette);
                drawSignal(graphics, wires, bWire, center, 173, palette);
            } else {
                drawSignal(graphics, wires, bWire, center, 111, palette);
            }

            boolean active = activeEvents.stream().anyMatch(id -> id.startsWith("fa[" + bit + "]."));
            drawBlock(graphics, center - gateWidth / 2, gateY, gateWidth, gateHeight, "FA", bit,
                    active ? ACCENT : palette.block(), active ? ACCENT : palette.border(), palette.text());
            graphics.setStroke(wireColor("sum[" + bit + "]", wires, palette));
            graphics.setLineWidth(signalWidth(wires.get("sum[" + bit + "]")));
            graphics.strokeLine(center, gateY + gateHeight, center, resultY - 10);
            drawValueCell(graphics, center, resultY, "sum[" + bit + "]", wires, palette);
        }

        for (int column = 0; column < BitWord.WIDTH - 1; column++) {
            int carryPosition = BitWord.WIDTH - 1 - column;
            double left = margin + (column + 0.5) * slot;
            double right = margin + (column + 1.5) * slot;
            drawLeftArrow(graphics, right, left, carryY, wireColor("carry[" + carryPosition + "]", wires, palette));
        }
        double lowBitCenter = margin + (BitWord.WIDTH - 0.5) * slot;
        drawWire(graphics, lowBitCenter, carryY, lowBitCenter + 8, carryY,
                wireColor("carry[0]", wires, palette));
        graphics.setFill(palette.muted());
        graphics.setTextAlign(TextAlignment.LEFT);
        graphics.fillText("Cin", lowBitCenter + 6, carryY - 5);

        String detailTitle = subtraction ? "SUBTRACTION CELL  ·  NOT(B) + A + CARRY-IN" : "FULL-ADDER CELL  ·  GATE-LEVEL DETAIL";
        drawAdderDetail(graphics, width, height, palette, wires, activeEvents, subtraction, detailTitle);
        drawLegend(graphics, width, height, palette);
    }

    private void drawAdderDetail(
            GraphicsContext graphics,
            double width,
            double height,
            Palette palette,
            Map<String, Boolean> wires,
            Set<String> activeEvents,
            boolean subtraction,
            String title) {
        int bit = detailBit(subtraction);
        double y = height - 127;
        double left = 42;
        graphics.setTextAlign(TextAlignment.LEFT);
        graphics.setFill(palette.text());
        graphics.fillText(title + "  /  BIT " + bit, left, y - 17);

        double firstX = left + (subtraction ? 115 : 82);
        double secondX = firstX + 156;
        double carryX = secondX + 142;
        double gateW = Math.min(47, Math.max(34, (width - left - 60) / 12));
        double gateH = 30;
        String aWire = "a[" + bit + "]";
        String bWire = subtraction ? "not-b[" + bit + "]" : "b[" + bit + "]";
        String carryIn = "carry[" + bit + "]";
        String propagate = "fa[" + bit + "].propagate";
        String generate = "fa[" + bit + "].generate";
        String carryTerm = "fa[" + bit + "].carry-term";
        String sum = "sum[" + bit + "]";
        String carryOut = "carry[" + (bit + 1) + "]";

        drawInputTag(graphics, left, y + 10, "A " + valueText(aWire, wires), wireColor(aWire, wires, palette));
        drawInputTag(graphics, left, y + 43, (subtraction ? "NOT B " : "B ") + valueText(bWire, wires),
                wireColor(bWire, wires, palette));
        drawInputTag(graphics, left, y + 76, "Cin " + valueText(carryIn, wires), wireColor(carryIn, wires, palette));

        if (subtraction) {
            drawGateSymbol(graphics, TraceEvent.GateType.NOT, left + 60, y + 39, 24, 20,
                    wireColor(bWire, wires, palette), activeEvents.contains("invert-b[" + bit + "]"));
        }
        double inputJunction = firstX - 10;
        drawWire(graphics, left + (subtraction ? 85 : 65), y + 19, inputJunction, y + 19,
                wireColor(aWire, wires, palette));
        drawWire(graphics, left + (subtraction ? 85 : 65), y + 52, inputJunction, y + 52,
                wireColor(bWire, wires, palette));
        drawWire(graphics, inputJunction, y + 19, inputJunction, y + 52,
                wireColor(aWire, wires, palette));
        drawWire(graphics, inputJunction, y + 19, firstX, y + 19, wireColor(aWire, wires, palette));
        drawWire(graphics, inputJunction, y + 52, firstX, y + 52, wireColor(bWire, wires, palette));

        drawGateSymbol(graphics, TraceEvent.GateType.XOR, firstX, y + 8, gateW, gateH,
                wireColor(propagate, wires, palette), activeEvents.contains("fa[" + bit + "].propagate.xor"));
        drawGateLabel(graphics, firstX, y + 43, gateW, "XOR");
        drawGateSymbol(graphics, TraceEvent.GateType.AND, firstX, y + 57, gateW, gateH,
                wireColor(generate, wires, palette), activeEvents.contains("fa[" + bit + "].propagate.and"));
        drawGateLabel(graphics, firstX, y + 92, gateW, "AND");

        drawWire(graphics, firstX + gateW, y + 19, secondX, y + 19, wireColor(propagate, wires, palette));
        drawWire(graphics, firstX + gateW, y + 68, carryX, y + 68, wireColor(generate, wires, palette));
        drawInputTag(graphics, secondX - 37, y + 76, "Cin " + valueText(carryIn, wires), wireColor(carryIn, wires, palette));
        drawWire(graphics, secondX - 7, y + 77, secondX + 7, y + 77, wireColor(carryIn, wires, palette));
        drawWire(graphics, secondX, y + 19, secondX, y + 73, wireColor(propagate, wires, palette));
        drawGateSymbol(graphics, TraceEvent.GateType.XOR, secondX, y + 8, gateW, gateH,
                wireColor(sum, wires, palette), activeEvents.contains("fa[" + bit + "].sum.xor"));
        drawGateLabel(graphics, secondX, y + 43, gateW, "XOR");
        drawGateSymbol(graphics, TraceEvent.GateType.AND, secondX, y + 57, gateW, gateH,
                wireColor(carryTerm, wires, palette), activeEvents.contains("fa[" + bit + "].sum.and"));
        drawGateLabel(graphics, secondX, y + 92, gateW, "AND");

        double orX = Math.min(width - gateW - 38, carryX + 58);
        drawWire(graphics, secondX + gateW, y + 77, orX, y + 77, wireColor(carryTerm, wires, palette));
        drawGateSymbol(graphics, TraceEvent.GateType.OR, orX, y + 51, gateW, gateH,
                wireColor(carryOut, wires, palette), activeEvents.contains("fa[" + bit + "].carry-or"));
        drawGateLabel(graphics, orX, y + 86, gateW, "OR");
        drawWire(graphics, secondX + gateW, y + 19, Math.min(width - 30, orX + gateW + 12), y + 19,
                wireColor(sum, wires, palette));
        drawWire(graphics, orX + gateW, y + 66, Math.min(width - 30, orX + gateW + 12), y + 66,
                wireColor(carryOut, wires, palette));
        graphics.setFill(wireColor(sum, wires, palette));
        graphics.setTextAlign(TextAlignment.LEFT);
        graphics.fillText("S=" + valueText(sum, wires), Math.min(width - 42, orX + gateW + 16), y + 23);
        graphics.setFill(wireColor(carryOut, wires, palette));
        graphics.fillText("Cout=" + valueText(carryOut, wires), Math.min(width - 72, orX + gateW + 16), y + 70);
    }

    private int detailBit(boolean subtraction) {
        NarrationEntry entry = playback.currentNarration().orElse(null);
        if (entry == null || entry.phase() != NarrationEntry.Phase.ADD) {
            return 0;
        }
        int offset = subtraction ? 2 : 1;
        return Math.max(0, Math.min(BitWord.WIDTH - 1, entry.tick() - offset));
    }

    private void drawMultiplier(
            GraphicsContext graphics,
            double width,
            double height,
            Palette palette,
            Map<String, Boolean> wires,
            Set<String> activeEvents) {
        graphics.setFill(palette.muted());
        graphics.setTextAlign(TextAlignment.LEFT);
        graphics.fillText("ARRAY MULTIPLIER  ·  16 × 16 AND MATRIX", 28, 48);
        double left = 74;
        double top = 77;
        double gridWidth = width - left - 24;
        double rowHeight = Math.min(16, (height - top - 85) / 16);
        double columnWidth = gridWidth / 16;
        double gateWidth = Math.min(24, columnWidth - 4);
        double gateHeight = Math.min(13, rowHeight - 2);
        graphics.setFont(Font.font("Monospaced", FontWeight.BOLD, 8));
        for (int column = 0; column < BitWord.WIDTH; column++) {
            int bit = BitWord.WIDTH - 1 - column;
            double center = left + (column + 0.5) * columnWidth;
            graphics.setFill(palette.muted());
            graphics.setTextAlign(TextAlignment.CENTER);
            graphics.fillText(Integer.toString(bit), center, top - 6);
        }
        for (int row = 0; row < BitWord.WIDTH; row++) {
            int rowBit = BitWord.WIDTH - 1 - row;
            double centerY = top + (row + 0.5) * rowHeight;
            graphics.setFill(INPUT);
            graphics.setTextAlign(TextAlignment.RIGHT);
            graphics.fillText(Integer.toString(rowBit), left - 9, centerY + 3);
            for (int column = 0; column < BitWord.WIDTH; column++) {
                int columnBit = BitWord.WIDTH - 1 - column;
                int position = rowBit + columnBit;
                String wire = "partial[" + rowBit + "][" + position + "]";
                String eventId = "partial-product[" + rowBit + "][" + columnBit + "]";
                double x = left + column * columnWidth + (columnWidth - gateWidth) / 2;
                double y = top + row * rowHeight + (rowHeight - gateHeight) / 2;
                drawGateSymbol(graphics, TraceEvent.GateType.AND, x, y, gateWidth, gateHeight,
                        wireColor(wire, wires, palette), activeEvents.contains(eventId));
            }
        }

        double rowY = top + rowHeight * BitWord.WIDTH + 20;
        graphics.setFont(Font.font("Monospaced", FontWeight.BOLD, 9));
        graphics.setFill(palette.text());
        graphics.setTextAlign(TextAlignment.LEFT);
        graphics.fillText("SUM ROWS", 28, rowY + 15);
        double rowStart = 108;
        double rowSlot = (width - rowStart - 26) / 15;
        Set<Integer> activeRows = activeEvents.stream()
                .filter(id -> id.startsWith("sum-row["))
                .map(id -> Integer.parseInt(id.substring("sum-row[".length(), id.indexOf(']'))))
                .collect(Collectors.toSet());
        for (int row = 1; row < BitWord.WIDTH; row++) {
            double x = rowStart + (row - 1) * rowSlot;
            String prefix = "product[" + row + "][";
            long completedBits = wires.keySet().stream().filter(wire -> wire.startsWith(prefix)).count();
            Color fill = activeRows.contains(row) ? ACCENT : completedBits >= BitWord.WIDTH - row
                    ? RESULT : palette.block();
            graphics.setFill(fill);
            graphics.fillRoundRect(x, rowY, Math.max(16, rowSlot - 4), 24, 6, 6);
            graphics.setFill(activeRows.contains(row) ? Color.WHITE : palette.text());
            graphics.setTextAlign(TextAlignment.CENTER);
            graphics.fillText(Integer.toString(row), x + Math.max(16, rowSlot - 4) / 2, rowY + 16);
        }
        graphics.setFill(palette.muted());
        graphics.setTextAlign(TextAlignment.LEFT);
        graphics.fillText("AND GATES  ·  SHIFTED PARTIAL PRODUCTS  ·  15 SUM ROWS", 28, height - 16);
    }

    private void drawDivider(GraphicsContext graphics, double width, double height, Palette palette, Map<String, Boolean> wires) {
        graphics.setFill(palette.muted());
        graphics.setTextAlign(TextAlignment.LEFT);
        graphics.fillText("RESTORING DIVIDER  ·  SUMMARY TRACE", 30, 54);
        double centerX = width / 2;
        double blockWidth = Math.min(310, width * 0.48);
        double blockHeight = 110;
        double blockX = centerX - blockWidth / 2;
        double blockY = height * 0.37;
        double inputX = 64;
        double outputX = width - 64;
        drawBus(graphics, inputX, blockY + 30, blockX, "DIVIDEND  A", "dividend", wires, palette);
        drawBus(graphics, inputX, blockY + 78, blockX, "DIVISOR  B", "divisor", wires, palette);
        NarrationEntry.Phase currentPhase = playback.currentNarration()
                .map(NarrationEntry::phase)
                .orElse(NarrationEntry.Phase.LOAD);
        boolean dividing = currentPhase == NarrationEntry.Phase.DIVIDE;
        drawBlock(graphics, blockX, blockY, blockWidth, blockHeight,
                dividing ? "SHIFT / SUBTRACT" : "DIVIDER", 16,
                dividing ? ACCENT : palette.block(), dividing ? ACCENT : palette.border(), palette.text());
        graphics.setFill(palette.muted());
        graphics.setTextAlign(TextAlignment.CENTER);
        graphics.fillText("16-bit restoring network", centerX, blockY + 66);
        graphics.setFill(RESULT);
        graphics.setTextAlign(TextAlignment.LEFT);
        if ("%".equals(calculator.operator())) {
            graphics.fillText("MODULO RESULT  " + Objects.requireNonNullElse(calculator.resultText(), "—"),
                    blockX, blockY + blockHeight + 32);
            graphics.fillText("QUOTIENT  " + quotientText(), blockX, blockY + blockHeight + 57);
        } else {
            graphics.fillText("QUOTIENT  " + Objects.requireNonNullElse(calculator.resultText(), "—"),
                    blockX, blockY + blockHeight + 32);
            graphics.fillText("REMAINDER  " + remainderText(), blockX, blockY + blockHeight + 57);
        }
        Color outputColor = currentPhase == NarrationEntry.Phase.RESULT
                ? themeColor(RESULT, palette)
                : currentPhase == NarrationEntry.Phase.DIVIDE ? ACCENT : palette.border();
        drawWire(graphics, blockX + blockWidth, blockY + blockHeight / 2, outputX, blockY + blockHeight / 2,
                outputColor);
        graphics.setFill(palette.muted());
        graphics.setTextAlign(TextAlignment.RIGHT);
        graphics.fillText("OUTPUT", width - 25, blockY + blockHeight / 2 - 8);
        graphics.setTextAlign(TextAlignment.LEFT);
        graphics.fillText("The divider trace is a short summary; no long-division animation is generated.", 30, height - 20);
    }

    private void drawBus(
            GraphicsContext graphics,
            double x,
            double y,
            double blockX,
            String label,
            String wirePrefix,
            Map<String, Boolean> wires,
            Palette palette) {
        graphics.setFont(Font.font("Monospaced", FontWeight.BOLD, 9));
        graphics.setFill(INPUT);
        graphics.setTextAlign(TextAlignment.LEFT);
        graphics.fillText(label, x, y - 10);
        graphics.setFont(Font.font("Monospaced", FontWeight.BOLD, 8));
        for (int column = 0; column < BitWord.WIDTH; column++) {
            int bit = BitWord.WIDTH - 1 - column;
            String wireId = wirePrefix + "[" + bit + "]";
            graphics.setFill(wireColor(wireId, wires, palette));
            graphics.fillText(valueText(wireId, wires), x + column * 9, y + 7);
        }
        drawWire(graphics, x, y + 16, blockX, y + 16,
                wireColor(wirePrefix + "[0]", wires, palette));
    }

    private String remainderText() {
        return calculator.trace().flatMap(trace -> trace.narrationEntries().stream()
                        .filter(entry -> entry.phase() == NarrationEntry.Phase.DIVIDE)
                        .map(NarrationEntry::text)
                        .findFirst())
                .map(text -> {
                    int remainder = text.lastIndexOf("remainder ");
                    return remainder < 0 ? "—" : text.substring(remainder + "remainder ".length()).replace(".", "");
                })
                .orElse("—");
    }

    private String quotientText() {
        return calculator.trace().flatMap(trace -> trace.narrationEntries().stream()
                        .filter(entry -> entry.phase() == NarrationEntry.Phase.DIVIDE)
                        .map(NarrationEntry::text)
                        .findFirst())
                .map(text -> {
                    int start = "Quotient ".length();
                    int end = text.indexOf(", remainder ");
                    return end < start ? "—" : text.substring(start, end);
                })
                .orElse("—");
    }

    private void drawBlock(
            GraphicsContext graphics,
            double x,
            double y,
            double width,
            double height,
            String label,
            int bit,
            Color fill,
            Color border,
            Color text) {
        graphics.setFill(fill);
        graphics.fillRoundRect(x, y, width, height, 10, 10);
        graphics.setStroke(border);
        graphics.setLineWidth(1.6);
        graphics.strokeRoundRect(x, y, width, height, 10, 10);
        graphics.setFill(text);
        graphics.setFont(Font.font("Monospaced", FontWeight.BOLD, Math.min(12, Math.max(8, width / 4))));
        graphics.setTextAlign(TextAlignment.CENTER);
        graphics.fillText(label, x + width / 2, y + height / 2 + 4);
        if ("FA".equals(label)) {
            graphics.setFill(border);
            graphics.setFont(Font.font("Monospaced", FontWeight.NORMAL, 8));
            graphics.fillText("b" + bit, x + width / 2, y + height - 4);
        }
    }

    private void drawGateSymbol(
            GraphicsContext graphics,
            TraceEvent.GateType type,
            double x,
            double y,
            double width,
            double height,
            Color color,
            boolean active) {
        Color stroke = active ? Color.WHITE : color;
        graphics.setStroke(stroke);
        graphics.setLineWidth(active ? 1.8 : 1.2);
        graphics.setFill(Color.TRANSPARENT);
        switch (type) {
            case AND -> {
                graphics.beginPath();
                graphics.moveTo(x, y);
                graphics.lineTo(x + width * 0.48, y);
                graphics.bezierCurveTo(x + width * 1.04, y, x + width * 1.04, y + height, x + width * 0.48, y + height);
                graphics.lineTo(x, y + height);
                graphics.closePath();
                graphics.stroke();
                graphics.strokeLine(x, y, x, y + height);
            }
            case OR -> {
                graphics.beginPath();
                graphics.moveTo(x, y);
                graphics.bezierCurveTo(x + width * 0.34, y + height * 0.05, x + width * 0.72, y + height * 0.12,
                        x + width, y + height / 2);
                graphics.bezierCurveTo(x + width * 0.72, y + height * 0.88, x + width * 0.34, y + height * 0.95,
                        x, y + height);
                graphics.bezierCurveTo(x + width * 0.18, y + height * 0.7, x + width * 0.18, y + height * 0.3, x, y);
                graphics.stroke();
            }
            case XOR -> {
                graphics.beginPath();
                graphics.moveTo(x - width * 0.13, y);
                graphics.bezierCurveTo(x + width * 0.05, y + height * 0.3, x + width * 0.05, y + height * 0.7,
                        x - width * 0.13, y + height);
                graphics.stroke();
                graphics.beginPath();
                graphics.moveTo(x, y);
                graphics.bezierCurveTo(x + width * 0.34, y + height * 0.05, x + width * 0.72, y + height * 0.12,
                        x + width, y + height / 2);
                graphics.bezierCurveTo(x + width * 0.72, y + height * 0.88, x + width * 0.34, y + height * 0.95,
                        x, y + height);
                graphics.bezierCurveTo(x + width * 0.18, y + height * 0.7, x + width * 0.18, y + height * 0.3, x, y);
                graphics.stroke();
            }
            case NOT -> {
                graphics.strokePolygon(
                        new double[] {x, x, x + width * 0.8},
                        new double[] {y, y + height, y + height / 2}, 3);
                graphics.strokeOval(x + width * 0.82, y + height / 2 - 3, 6, 6);
            }
            default -> {
                return;
            }
        }
        if (type == TraceEvent.GateType.AND || type == TraceEvent.GateType.OR || type == TraceEvent.GateType.XOR) {
            graphics.strokeLine(x - 6, y + height * 0.28, x, y + height * 0.28);
            graphics.strokeLine(x - 6, y + height * 0.72, x, y + height * 0.72);
            graphics.strokeLine(x + width, y + height / 2, x + width + 6, y + height / 2);
        }
    }

    private void drawGateLabel(GraphicsContext graphics, double x, double y, double width, String label) {
        graphics.setFill(DIM);
        graphics.setFont(Font.font("Monospaced", FontWeight.BOLD, 8));
        graphics.setTextAlign(TextAlignment.CENTER);
        graphics.fillText(label, x + width / 2, y);
    }

    private void drawInputTag(GraphicsContext graphics, double x, double y, String label, Color color) {
        graphics.setFill(color);
        graphics.setFont(Font.font("Monospaced", FontWeight.BOLD, 9));
        graphics.setTextAlign(TextAlignment.LEFT);
        graphics.fillText(label, x, y);
    }

    private void drawSignal(GraphicsContext graphics, Map<String, Boolean> wires, String wireId, double x, double y, Palette palette) {
        Color color = wireColor(wireId, wires, palette);
        graphics.setStroke(color);
        graphics.setLineWidth(signalWidth(wires.get(wireId)));
        graphics.strokeLine(x, y + 4, x, y + 23);
        graphics.setFill(color);
        graphics.setTextAlign(TextAlignment.CENTER);
        graphics.setFont(Font.font("Monospaced", FontWeight.BOLD, 9));
        graphics.fillText(valueText(wireId, wires), x, y);
    }

    private void drawValueCell(GraphicsContext graphics, double center, double y, String wireId,
            Map<String, Boolean> wires, Palette palette) {
        Color color = wireColor(wireId, wires, palette);
        graphics.setFill(palette.block());
        graphics.fillRoundRect(center - 11, y - 10, 22, 20, 5, 5);
        graphics.setStroke(color);
        graphics.setLineWidth(1);
        graphics.strokeRoundRect(center - 11, y - 10, 22, 20, 5, 5);
        graphics.setFill(color);
        graphics.setTextAlign(TextAlignment.CENTER);
        graphics.setFont(Font.font("Monospaced", FontWeight.BOLD, 10));
        graphics.fillText(valueText(wireId, wires), center, y + 4);
    }

    private void drawLeftArrow(GraphicsContext graphics, double fromX, double toX, double y, Color color) {
        drawWire(graphics, fromX, y, toX + 5, y, color);
        graphics.setFill(color);
        graphics.fillPolygon(new double[] {toX, toX + 7, toX + 7}, new double[] {y, y - 4, y + 4}, 3);
    }

    private void drawWire(GraphicsContext graphics, double x1, double y1, double x2, double y2, Color color) {
        graphics.setStroke(color);
        graphics.setLineWidth(color.getOpacity() > 0.65 ? 1.8 : 1.0);
        graphics.strokeLine(x1, y1, x2, y2);
    }

    private void drawLegend(GraphicsContext graphics, double width, double height, Palette palette) {
        double y = height - 18;
        double x = width - 330;
        graphics.setFont(Font.font("Monospaced", FontWeight.BOLD, 8));
        graphics.setTextAlign(TextAlignment.LEFT);
        for (LegendItem item : List.of(new LegendItem(INPUT, "INPUT"), new LegendItem(CARRY, "CARRY"),
                new LegendItem(RESULT, "RESULT"), new LegendItem(ERROR, "ERROR"))) {
            Color color = themeColor(item.color(), palette);
            graphics.setFill(color);
            graphics.fillOval(x, y - 7, 7, 7);
            graphics.fillText(item.label(), x + 11, y);
            x += 78;
        }
    }

    private Color wireColor(String wireId, Map<String, Boolean> wires, Palette palette) {
        Color base = wireId.startsWith("carry[") || wireId.contains("carry") ? CARRY
                : wireId.startsWith("sum[") || wireId.startsWith("product[") || wireId.startsWith("partial[")
                        || wireId.startsWith("signed-product[") ? RESULT : INPUT;
        Color themed = themeColor(base, palette);
        Boolean value = wires.get(wireId);
        return value == null ? themed.deriveColor(0, 0.55, 0.8, 0.32)
                : value ? themed : themed.deriveColor(0, 0.5, 0.7, 0.32);
    }

    private Color themeColor(Color color, Palette palette) {
        if (settings.theme() == Theme.DARK) {
            return color;
        }
        if (color.equals(INPUT)) {
            return Color.web("#147C91");
        }
        if (color.equals(CARRY)) {
            return Color.web("#A9640C");
        }
        if (color.equals(RESULT)) {
            return Color.web("#16805B");
        }
        if (color.equals(ERROR)) {
            return Color.web("#B73742");
        }
        return palette.muted();
    }

    private double signalWidth(Boolean value) {
        return Boolean.TRUE.equals(value) ? 2.4 : 1.0;
    }

    private String valueText(String wireId, Map<String, Boolean> wires) {
        Boolean value = wires.get(wireId);
        return value == null ? "·" : value ? "1" : "0";
    }

    private String flagValue(Flags flags, String name, Mode mode) {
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

    private String operationName(String operator) {
        return switch (operator) {
            case "+" -> "RIPPLE-CARRY ADDITION";
            case "-" -> "TWO'S-COMPLEMENT SUBTRACTION";
            case "*" -> "ARRAY MULTIPLICATION";
            case "/" -> "BINARY DIVISION";
            default -> "BINARY MODULO";
        };
    }

    private String toCss(Color color) {
        return String.format(Locale.ROOT, "#%02X%02X%02X", (int) (color.getRed() * 255),
                (int) (color.getGreen() * 255), (int) (color.getBlue() * 255));
    }

    private record LegendItem(Color color, String label) {
    }

    private record Palette(Color background, Color block, Color border, Color text, Color muted) {
        private static Palette forTheme(Theme theme) {
            return theme == Theme.DARK
                    ? new Palette(Color.web("#111A28"), Color.web("#202C3D"), Color.web("#3A4B64"),
                            Color.web("#E8F0FC"), Color.web("#A5B3C8"))
                    : new Palette(Color.web("#F7FAFE"), Color.web("#E9EFF7"), Color.web("#C9D5E5"),
                            Color.web("#17243A"), Color.web("#596A83"));
        }
    }
}
