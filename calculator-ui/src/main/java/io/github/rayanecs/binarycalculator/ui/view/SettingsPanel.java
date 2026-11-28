package io.github.rayanecs.binarycalculator.ui.view;

import io.github.rayanecs.binarycalculator.core.alu.Mode;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel.Theme;
import java.util.Locale;
import java.util.Objects;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Presents the calculator's mode, theme, sound, and animation-speed settings. */
public final class SettingsPanel extends Dialog<ButtonType> {
    /** Creates a themed settings dialog owned by the calculator window. */
    public SettingsPanel(Window owner, SettingsViewModel settings) {
        Objects.requireNonNull(settings, "settings");
        if (owner != null) {
            initOwner(owner);
        }
        setTitle("Calculator settings");
        setResizable(false);
        getDialogPane().getStyleClass().add("calculator-root");
        getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        getDialogPane().setPrefWidth(440);
        getDialogPane().setContent(createContent(settings));
        applyTheme(settings);
        settings.themeProperty().addListener((observable, previous, current) -> applyTheme(settings));
    }

    private VBox createContent(SettingsViewModel settings) {
        Label title = new Label("Settings");
        title.getStyleClass().add("settings-title");
        Label description = new Label("Adjust how the calculator looks, sounds, and plays its trace.");
        description.getStyleClass().add("settings-description");

        RadioButton signed = new RadioButton("Signed · two's complement");
        RadioButton unsigned = new RadioButton("Unsigned · 0 to 65535");
        ToggleGroup modes = new ToggleGroup();
        signed.setToggleGroup(modes);
        unsigned.setToggleGroup(modes);
        signed.setSelected(settings.mode() == Mode.SIGNED);
        unsigned.setSelected(settings.mode() == Mode.UNSIGNED);
        signed.setOnAction(event -> settings.setMode(Mode.SIGNED));
        unsigned.setOnAction(event -> settings.setMode(Mode.UNSIGNED));
        signed.setAccessibleText("Signed mode, two's complement");
        unsigned.setAccessibleText("Unsigned mode, zero through 65535");
        Label modeLabel = sectionLabel("Number mode");
        modeLabel.setLabelFor(signed);
        VBox modeChoices = new VBox(10, signed, unsigned);

        ComboBox<String> theme = new ComboBox<>();
        theme.getItems().setAll("Light", "Dark");
        theme.setValue(themeName(settings.theme()));
        theme.setAccessibleText("Color theme");
        theme.setMaxWidth(Double.MAX_VALUE);
        Label themeLabel = sectionLabel("Theme");
        themeLabel.setLabelFor(theme);
        theme.valueProperty().addListener((observable, previous, value) -> {
            if (value != null) {
                settings.setTheme("Dark".equals(value) ? Theme.DARK : Theme.LIGHT);
            }
        });
        settings.themeProperty().addListener((observable, previous, value) -> theme.setValue(themeName(value)));

        CheckBox sound = new CheckBox("Sound effects");
        sound.setSelected(settings.soundEnabled());
        sound.setAccessibleHelp("Plays synthesized gate, carry, result, and error sounds.");
        sound.selectedProperty().addListener((observable, previous, value) -> settings.setSoundEnabled(value));
        settings.soundEnabledProperty().addListener((observable, previous, value) -> {
            if (sound.isSelected() != value) {
                sound.setSelected(value);
            }
        });

        Slider speed = new Slider(0.5, 4.0, settings.animationSpeed());
        speed.setShowTickMarks(true);
        speed.setMajorTickUnit(1.0);
        speed.setBlockIncrement(0.25);
        speed.setAccessibleText("Animation speed");
        speed.setAccessibleHelp("Adjust trace playback from half speed to four times speed.");
        speed.valueProperty().addListener((observable, previous, value) ->
                settings.setAnimationSpeed(value.doubleValue()));
        Label speedLabel = sectionLabel("Animation speed");
        speedLabel.setLabelFor(speed);
        Label speedValue = new Label();
        speedValue.getStyleClass().add("settings-value");
        speedValue.textProperty().bind(Bindings.createStringBinding(
                () -> String.format(Locale.ROOT, "%.1f×", speed.getValue()), speed.valueProperty()));
        HBox speedRow = new HBox(12, speed, speedValue);
        speedRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(speed, Priority.ALWAYS);

        VBox content = new VBox(16,
                title,
                description,
                modeLabel,
                modeChoices,
                themeLabel,
                theme,
                sound,
                speedLabel,
                speedRow);
        content.getStyleClass().add("settings-content");
        content.setPadding(new Insets(22, 24, 24, 24));
        return content;
    }

    private void applyTheme(SettingsViewModel settings) {
        String theme = settings.theme() == Theme.LIGHT ? "light.css" : "dark.css";
        getDialogPane().getStylesheets().setAll(
                getClass().getResource("calculator.css").toExternalForm(),
                getClass().getResource(theme).toExternalForm());
        getDialogPane().applyCss();
    }

    private Label sectionLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("settings-section-title");
        return label;
    }

    private String themeName(Theme theme) {
        return theme == Theme.LIGHT ? "Light" : "Dark";
    }
}
