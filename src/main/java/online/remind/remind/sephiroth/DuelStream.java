package online.remind.remind.sephiroth;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import javax.sound.sampled.AudioFormat;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;

/** Positions are stereo sample frames in the bundled 48 kHz records. */
final class DuelStream implements AudioStream {
    static final int START = 32 * 48000;
    static final int BLEND = 2400;
    static final int KH1 = 9213703, KH2 = 4607989;
    private final byte[] ogg;
    private final int join;
    private Decoder current, next;
    private int position;

    DuelStream(byte[] ogg, int period) throws IOException {
        this.ogg = ogg;
        join = START + period;
        current = new Decoder(ogg);
    }

    @Override public AudioFormat getFormat() { return current.stream.getFormat(); }

    @Override public ByteBuffer read(int requested) throws IOException {
        ByteBuffer result = ByteBuffer.allocateDirect(requested).order(ByteOrder.nativeOrder());
        // Decode the next intro gradually, well ahead of the handoff.
        if (next == null) next = new Decoder(ogg);
        next.advanceTo(Math.min(START, next.frame + requested / 4));
        while (result.remaining() >= 4) {
            if (position < join) {
                int count = Math.min(join - position, result.remaining() / 4);
                current.transfer(count, result);
                position += count;
            } else {
                next.advanceTo(START);
                int i = position - join;
                float w = (float)i / (BLEND - 1);
                w = w * w * (3 - 2 * w);
                current.ensure();
                next.ensure();
                for (int channel = 0; channel < 2; channel++) {
                    short a = current.data.getShort(), b = next.data.getShort();
                    result.putShort((short)Math.round(a + w * (b - a)));
                }
                current.frame++;
                next.frame++;
                if (++position == join + BLEND) {
                    current.close();
                    current = next;
                    next = new Decoder(ogg);
                    position = START + BLEND;
                }
            }
        }
        return result.flip();
    }

    @Override public void close() throws IOException {
        try { current.close(); } finally { if (next != null) next.close(); }
    }

    private static final class Decoder implements Closeable {
        final JOrbisAudioStream stream;
        ByteBuffer data = ByteBuffer.allocate(0);
        int frame;

        Decoder(byte[] ogg) throws IOException {
            stream = new JOrbisAudioStream(new ByteArrayInputStream(ogg));
            AudioFormat f = stream.getFormat();
            if (f.getFrameSize() != 4 || f.getSampleRate() != 48000 || f.getChannels() != 2) {
                close();
                throw new IOException("Expected stereo 48 kHz for Sephiroth music");
            }
        }

        void ensure() throws IOException {
            if (data.hasRemaining()) return;
            data = stream.read(65536).order(ByteOrder.nativeOrder());
            if (!data.hasRemaining()) throw new EOFException("Sephiroth music ended before loop point");
        }

        void advanceTo(int target) throws IOException {
            if (frame < target) transfer(target - frame, null);
        }

        void transfer(int count, ByteBuffer dest) throws IOException {
            while (count > 0) {
                ensure();
                int n = Math.min(count, data.remaining() / 4);
                if (dest != null) dest.put(data.slice(data.position(), n * 4));
                data.position(data.position() + n * 4);
                frame += n;
                count -= n;
            }
        }

        @Override public void close() throws IOException { stream.close(); }
    }
}
