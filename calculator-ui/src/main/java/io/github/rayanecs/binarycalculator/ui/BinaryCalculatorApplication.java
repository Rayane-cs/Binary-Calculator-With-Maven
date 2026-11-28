package io.github.rayanecs.binarycalculator.ui;

import io.github.rayanecs.binarycalculator.ui.audio.SoundEffectsController;
import io.github.rayanecs.binarycalculator.ui.audio.SynthesizedSoundEffects;
import io.github.rayanecs.binarycalculator.ui.view.CalculatorShellView;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorSessionViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.PlaybackViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.Stage;

/** Starts the resizable JavaFX binary calculator window. */
public class BinaryCalculatorApplication extends Application {
    private SynthesizedSoundEffects synthesizedSounds;
    private SoundEffectsController soundEffectsController;

    @Override
    public void start(Stage stage) {
        Clipboard systemClipboard = Clipboard.getSystemClipboard();
        CalculatorViewModel calculator = new CalculatorViewModel(text -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(text);
            systemClipboard.setContent(content);
        });
        PlaybackViewModel playback = new PlaybackViewModel();
        SettingsViewModel settings = new SettingsViewModel(calculator, playback);
        CalculatorSessionViewModel session = new CalculatorSessionViewModel(calculator, playback);
        synthesizedSounds = new SynthesizedSoundEffects();
        soundEffectsController = new SoundEffectsController(calculator, playback, settings, synthesizedSounds::play);
        CalculatorShellView view = new CalculatorShellView(calculator, playback, settings, session);
        Scene scene = new Scene(view, WindowDefaults.INITIAL_WIDTH, WindowDefaults.INITIAL_HEIGHT);
        view.applyTheme(scene);
        stage.setTitle(WindowDefaults.WINDOW_TITLE);
        stage.setScene(scene);
        stage.setResizable(WindowDefaults.WINDOW_RESIZABLE);
        stage.setMinWidth(1050);
        stage.setMinHeight(700);
        stage.show();
    }

    @Override
    public void stop() {
        if (synthesizedSounds != null) {
            synthesizedSounds.close();
        }
    }
}
