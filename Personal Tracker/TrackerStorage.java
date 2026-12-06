import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

public class TrackerStorage {
    private final Path dataFile;

    public TrackerStorage() {
        this(Paths.get(System.getProperty("user.home"), ".personal-tracker", "tracker-data.ser"));
    }

    TrackerStorage(Path dataFile) {
        this.dataFile = dataFile.toAbsolutePath();
    }

    public TrackerData load() throws IOException, ClassNotFoundException {
        if (!Files.exists(dataFile)) {
            return new TrackerData();
        }
        try (ObjectInputStream input = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(dataFile)))) {
            Object stored = input.readObject();
            if (!(stored instanceof TrackerData)) {
                throw new IOException("The saved data file has an unsupported format.");
            }
            return (TrackerData) stored;
        }
    }

    public void save(TrackerData data) throws IOException {
        Path parent = dataFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporaryFile = dataFile.resolveSibling(dataFile.getFileName().toString() + ".tmp");
        try {
            try (ObjectOutputStream output = new ObjectOutputStream(
                    new BufferedOutputStream(Files.newOutputStream(temporaryFile)))) {
                output.writeObject(data);
            }
            try {
                Files.move(temporaryFile, dataFile,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }
}
