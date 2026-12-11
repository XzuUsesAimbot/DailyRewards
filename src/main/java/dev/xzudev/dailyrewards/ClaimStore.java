package dev.xzudev.dailyrewards;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.UUID;

/** UUID records are replaced atomically. Legacy timestamps count as a day-one claim. */
final class ClaimStore {
    record Progress(long last, int day) {
        int completed(long now, long cooldown, long window) {
            if (last == 0) return 0;
            long elapsed = now - last;
            if (elapsed >= cooldown && (day == 7 || elapsed - cooldown >= window)) return 0;
            return day;
        }
        long remaining(long now, long cooldown) {
            return last == 0 ? 0 : Math.max(0, last + cooldown - now);
        }
    }

    private final Path directory;

    ClaimStore(Path directory) throws IOException {
        this.directory = Files.createDirectories(directory);
    }

    Progress read(UUID id) throws IOException {
        try (var file = FileChannel.open(directory.resolve(id.toString()), StandardOpenOption.READ)) {
            long size = file.size();
            if (size != Long.BYTES && size != Long.BYTES + Integer.BYTES) throw new IOException("Invalid claim size for " + id);
            var buffer = ByteBuffer.allocate((int) size);
            while (buffer.hasRemaining()) if (file.read(buffer) < 0) throw new IOException("Truncated claim for " + id);
            long time = buffer.flip().getLong();
            int day = buffer.hasRemaining() ? buffer.getInt() : 1;
            if (time <= 0 || time > Long.MAX_VALUE - Integer.MAX_VALUE * 1000L || day < 1 || day > 7) throw new IOException("Invalid claim for " + id);
            return new Progress(time, day);
        } catch (NoSuchFileException missing) {
            if (!Files.isDirectory(directory)) throw new IOException("Claim directory missing", missing);
            return new Progress(0, 0);
        }
    }

    void record(UUID id, Progress progress) throws IOException {
        Path temp = Files.createTempFile(directory, "claim-", ".tmp");
        try {
            try (var file = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                var buffer = ByteBuffer.allocate(Long.BYTES + Integer.BYTES).putLong(progress.last()).putInt(progress.day()).flip();
                while (buffer.hasRemaining()) file.write(buffer);
                file.force(true);
            }
            Files.move(temp, directory.resolve(id.toString()), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
