package id.training.bni.sesi2.upload;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
class PngStorage {
    private static final int MAX_DIMENSION = 1024;
    private static final long MAX_FILE_BYTES = 2L * 1024 * 1024;
    private final Path directory;

    PngStorage(@Value("${lab.upload-directory}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    UUID store(MultipartFile file) throws IOException {
        if (file.isEmpty() || file.getSize() > MAX_FILE_BYTES) {
            throw new InvalidUploadException();
        }
        BufferedImage image = readPng(file);
        Files.createDirectories(directory);
        UUID id = UUID.randomUUID();
        Path temporary = Files.createTempFile(directory, ".upload-", ".tmp");
        try {
            try (var output = Files.newOutputStream(temporary)) {
                if (!ImageIO.write(image, "png", output)) {
                    throw new IOException("PNG encoder tidak tersedia.");
                }
            }
            Path target = directory.resolve(id + ".png");
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, target);
            }
            return id;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private BufferedImage readPng(MultipartFile file) {
        try (var stream = new MemoryCacheImageInputStream(file.getInputStream())) {
            var readers = ImageIO.getImageReadersByFormatName("png");
            if (!readers.hasNext()) {
                throw new IllegalStateException("PNG decoder tidak tersedia.");
            }
            var reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width < 1 || height < 1 || width > MAX_DIMENSION || height > MAX_DIMENSION) {
                    throw new InvalidUploadException();
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException invalidFile) {
            throw new InvalidUploadException();
        }
    }
}
