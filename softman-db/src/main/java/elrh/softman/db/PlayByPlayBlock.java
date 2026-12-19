package elrh.softman.db;

import elrh.softman.logic.core.data.MatchPlayByPlay;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor
public class PlayByPlayBlock {

    private static final int FORMAT_VERSION = 2;
    private static final int MAX_UNCOMPRESSED_BYTES = 64 * 1024 * 1024;
    private static final int MAX_EVENTS = 1_000_000;

    private UUID matchId;
    private byte[] compressed;

    PlayByPlayBlock(UUID matchId, List<MatchPlayByPlay> plays) throws IOException {
        this.matchId = matchId;
        if (plays.size() > MAX_EVENTS) {
            throw new IOException("Play-by-play event count exceeds the limit");
        }
        var raw = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(raw)) {
            out.writeInt(FORMAT_VERSION);
            out.writeInt(plays.size());
            for (var play : plays) {
                if (!matchId.equals(play.getMatchId())) {
                    throw new IOException("Play-by-play match ID does not match its block");
                }
                out.writeLong(play.getId().getMostSignificantBits());
                out.writeLong(play.getId().getLeastSignificantBits());
                out.writeInt(play.getOrd());
                writeString(out, play.getEventType());
                out.writeInt(play.getData().size());
                for (var value : play.getData()) {
                    writeString(out, value);
                }
            }
        }
        if (raw.size() > MAX_UNCOMPRESSED_BYTES) {
            throw new IOException("Play-by-play block exceeds the size limit");
        }
        var buffer = new ByteArrayOutputStream();
        try (var out = new DeflaterOutputStream(buffer)) {
            raw.writeTo(out);
        }
        compressed = buffer.toByteArray();
    }

    List<MatchPlayByPlay> unpack() throws IOException {
        byte[] raw = decompress(compressed);
        try (var in = new DataInputStream(new ByteArrayInputStream(raw))) {
            if (in.readInt() != FORMAT_VERSION) {
                throw new IOException("Unsupported play-by-play block version");
            }
            int count = in.readInt();
            if (count < 0 || count > MAX_EVENTS) {
                throw new IOException("Invalid play-by-play event count: " + count);
            }
            var plays = new ArrayList<MatchPlayByPlay>();
            for (int i = 0; i < count; i++) {
                var play = new MatchPlayByPlay();
                play.setMatchPlayByPlayId(new UUID(in.readLong(), in.readLong()));
                play.setMatchId(matchId);
                play.setOrd(in.readInt());
                play.setEventType(readString(in));
                int values = in.readInt();
                if (values < 0 || values > 32) {
                    throw new IOException("Invalid play-by-play value count: " + values);
                }
                var data = new ArrayList<String>(values);
                for (int j = 0; j < values; j++) {
                    data.add(readString(in));
                }
                play.setData(data);
                try {
                    play.event();
                } catch (IllegalArgumentException ex) {
                    throw new IOException("Invalid play-by-play event type", ex);
                }
                plays.add(play);
            }
            if (in.read() != -1) {
                throw new IOException("Unexpected data after play-by-play block");
            }
            return plays;
        }
    }

    private static byte[] decompress(byte[] compressed) throws IOException {
        if (compressed == null) {
            throw new IOException("Missing play-by-play block");
        }
        try (var in = new InflaterInputStream(new ByteArrayInputStream(compressed))) {
            byte[] raw = in.readNBytes(MAX_UNCOMPRESSED_BYTES + 1);
            if (raw.length > MAX_UNCOMPRESSED_BYTES) {
                throw new IOException("Play-by-play block exceeds the size limit");
            }
            return raw;
        }
    }

    private static void writeString(DataOutputStream out, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    private static String readString(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 0 || length > in.available()) {
            throw new IOException("Invalid play-by-play string length: " + length);
        }
        return new String(in.readNBytes(length), StandardCharsets.UTF_8);
    }
}
