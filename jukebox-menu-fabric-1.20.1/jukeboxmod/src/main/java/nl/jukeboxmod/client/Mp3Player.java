package nl.jukeboxmod.client;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import nl.jukeboxmod.JukeboxMod;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.SourceDataLine;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Speelt een mp3 af in een eigen thread (decoderen met JLayer, afspelen met javax.sound). */
public final class Mp3Player {
    private final Path file;
    private volatile boolean stopped;
    private volatile boolean finished;
    private volatile float volume = 1.0f;
    private volatile SourceDataLine line;

    public Mp3Player(Path file) {
        this.file = file;
    }

    public void start() {
        Thread thread = new Thread(this::run, "jukeboxmod-player");
        thread.setDaemon(true);
        thread.start();
    }

    /** 0.0 = stil, 1.0 = vol volume. */
    public void setVolume(float volume) {
        this.volume = Math.max(0f, Math.min(1f, volume));
    }

    public boolean isFinished() {
        return finished;
    }

    public void stop() {
        stopped = true;
        closeLine();
    }

    private void closeLine() {
        SourceDataLine l = line;
        if (l != null) {
            try {
                l.flush();
                l.close();
            } catch (Exception ignored) {
            }
        }
    }

    private void run() {
        try (InputStream in = new BufferedInputStream(Files.newInputStream(file))) {
            Bitstream bitstream = new Bitstream(in);
            Decoder decoder = new Decoder();
            Header header;

            while (!stopped && (header = bitstream.readFrame()) != null) {
                SampleBuffer samples = (SampleBuffer) decoder.decodeFrame(header, bitstream);

                if (line == null) {
                    AudioFormat format = new AudioFormat(samples.getSampleFrequency(), 16, samples.getChannelCount(), true, false);
                    SourceDataLine newLine = AudioSystem.getSourceDataLine(format);
                    newLine.open(format, 64 * 1024);
                    newLine.start();
                    line = newLine;
                }

                applyVolume();

                short[] pcm = samples.getBuffer();
                int length = samples.getBufferLength();
                byte[] bytes = new byte[length * 2];
                for (int i = 0; i < length; i++) {
                    bytes[2 * i] = (byte) pcm[i];
                    bytes[2 * i + 1] = (byte) (pcm[i] >> 8);
                }
                line.write(bytes, 0, bytes.length);
                bitstream.closeFrame();
            }

            if (!stopped && line != null) {
                line.drain();
            }
        } catch (Exception e) {
            if (!stopped) {
                JukeboxMod.LOGGER.warn("Afspelen van {} mislukt", file, e);
            }
        } finally {
            closeLine();
            finished = true;
        }
    }

    private void applyVolume() {
        SourceDataLine l = line;
        if (l == null || !l.isControlSupported(FloatControl.Type.MASTER_GAIN)) return;
        FloatControl gain = (FloatControl) l.getControl(FloatControl.Type.MASTER_GAIN);
        float v = volume;
        float db = v <= 0.0001f ? gain.getMinimum() : (float) (20.0 * Math.log10(v));
        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
    }
}
