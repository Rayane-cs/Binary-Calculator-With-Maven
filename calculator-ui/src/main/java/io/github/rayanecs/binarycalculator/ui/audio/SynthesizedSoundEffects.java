package io.github.rayanecs.binarycalculator.ui.audio;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/** Generates short PCM tones with Java Sound and plays them off the JavaFX thread. */
public final class SynthesizedSoundEffects implements AutoCloseable {
    private static final float SAMPLE_RATE = 22_050;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    private final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "calculator-sound");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicBoolean closed = new AtomicBoolean();
    private SourceDataLine line;
    private boolean unavailable;

    /** Queues a synthesized cue without blocking the calling thread. */
    public void play(SoundCue cue) {
        Objects.requireNonNull(cue, "cue");
        if (closed.get()) {
            return;
        }
        try {
            worker.execute(() -> playTone(cue));
        } catch (RejectedExecutionException ignored) {
            // Shutdown can race with a final trace event.
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        worker.execute(this::closeLine);
        worker.shutdown();
    }

    private void playTone(SoundCue cue) {
        if (unavailable) {
            return;
        }
        try {
            openLine();
            byte[] tone = samples(cue);
            line.write(tone, 0, tone.length);
        } catch (LineUnavailableException | RuntimeException exception) {
            unavailable = true;
        }
    }

    private void openLine() throws LineUnavailableException {
        if (line == null) {
            line = (SourceDataLine) AudioSystem.getLine(new DataLine.Info(SourceDataLine.class, FORMAT));
            line.open(FORMAT);
            line.start();
        }
    }

    private byte[] samples(SoundCue cue) {
        int count = sampleCount(cue);
        byte[] samples = new byte[count * 2];
        for (int index = 0; index < count; index++) {
            double time = (double) index / SAMPLE_RATE;
            double fadeIn = Math.min(1.0, index / (SAMPLE_RATE * 0.004));
            double fadeOut = Math.min(1.0, (count - index) / (SAMPLE_RATE * 0.012));
            short sample = (short) (Math.sin(2 * Math.PI * cue.frequency() * time)
                    * cue.volume() * fadeIn * fadeOut * Short.MAX_VALUE);
            samples[index * 2] = (byte) sample;
            samples[index * 2 + 1] = (byte) (sample >> 8);
        }
        return samples;
    }

    private int sampleCount(SoundCue cue) {
        return (int) (SAMPLE_RATE * cue.durationMillis() / 1000);
    }

    private void closeLine() {
        if (line != null) {
            line.drain();
            line.close();
        }
    }
}
