package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.service.ImageUploadService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.nio.file.LinkOption;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.UUID;

@Service
public class ImageUploadServiceImpl implements ImageUploadService {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private static final long MAX_IMAGE_PIXELS = 12_000_000L;
    private final Path productDirectory;

    private final Path profileDirectory;

    public ImageUploadServiceImpl(
            @Value("${app.upload.profile-directory}") String profileDirectory,
            @Value("${app.upload.product-directory}") String productDirectory
    ) {
        this.profileDirectory = Path.of(profileDirectory)
                .toAbsolutePath()
                .normalize();

        this.productDirectory = Path.of(productDirectory)
                .toAbsolutePath()
                .normalize();
    }

    @Override
    public ApiResponseDTO uploadProfileImage(
            UUID userId,
            MultipartFile file
    ) {
        if (file == null || file.isEmpty()) {
            throw new ApiException("Please select an image", 400);
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ApiException("Image must not exceed 5 MB", 400);
        }

        BufferedImage image = readImage(file);

        Path destination = profileDirectory.resolve(userId + ".png");
        Path temporaryFile = null;

        try {
            Files.createDirectories(profileDirectory);

            temporaryFile = Files.createTempFile(
                    profileDirectory, /* Directory where the temporary file is created */
                    "profile-", /* 	Prefix of the file name */
                    ".png" /* Suffix or extension of the file name */
            );

            boolean written = ImageIO.write(
                    image, /* 	Decoded BufferedImage that we want to store */
                    "png",
                    temporaryFile.toFile() /* File where the encoded image should be written, Converts the Path object into File object.*/
            );

            if (!written) {
                throw new ApiException("Could not encode the image", 500);
            }

            Files.move(
                    temporaryFile,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING /* If a file with this exact same name already exists at the destination, overwrite it with the new one instead of throwing an error. */
            );

            return new ApiResponseDTO(
                    "Profile image uploaded successfully",
                    200
            );

        } catch (IOException exception) {
            throw new ApiException("Could not store profile image", 500);

        } finally {
            if (temporaryFile != null) {
                try {
                    Files.deleteIfExists(temporaryFile);
                } catch (IOException ignored) {
                    // Cleanup failure must not replace the original result.
                }
            }
        }
    }

    @Override
    public Resource getProfileImage(UUID userId) {
        Path imagePath = profileDirectory.resolve(userId + ".png");

        if (!Files.isRegularFile(imagePath)
                || !Files.isReadable(imagePath)) {
            throw new ApiException("Profile image not found", 404);
        }

        return new FileSystemResource(imagePath);
    }

    private BufferedImage readImage(MultipartFile file) {

        try (InputStream source = file.getInputStream();
             ImageInputStream input = ImageIO.createImageInputStream(source)) {

            if (input == null) {
                throw new ApiException("Could not read image", 400);
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw new ApiException(
                        "Please upload a valid JPEG, PNG, or BMP image",
                        400
                );
            }

            ImageReader reader = readers.next();

            try {
                String format = reader.getFormatName();

                if (!format.equalsIgnoreCase("JPEG")
                        && !format.equalsIgnoreCase("PNG")
                        && !format.equalsIgnoreCase("BMP")) {
                    throw new ApiException(
                            "Only JPEG, PNG, and BMP images are supported",
                            400
                    );
                }

                reader.setInput(input);

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0
                        || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw new ApiException(
                            "Image must not exceed 12 million pixels",
                            400
                    );
                }

                BufferedImage image = reader.read(0);

                if (image == null) {
                    throw new ApiException("Invalid image content", 400);
                }

                return image;

            } finally {
                reader.dispose();
            }

        } catch (IOException exception) {
            throw new ApiException("Could not read image content", 400);
        }
    }

    @Override
    public String storeVariationImage(
            UUID productId,
            UUID variationId,
            MultipartFile file,
            boolean primary
    ) {
        if (file == null || file.isEmpty()) {
            throw new ApiException("Image file must not be empty", 400);
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ApiException("Each image must not exceed 5 MB", 400);
        }

        BufferedImage image = readImage(file);

        Path variationDirectory = productDirectory
                .resolve(productId.toString())
                .resolve("variations")
                .resolve(variationId.toString());

        String filename = variationId
                + (primary ? "-primary-" : "-secondary-")
                + UUID.randomUUID()
                + ".png";

        Path destination = variationDirectory.resolve(filename);

        Path temporaryFile = null;

        try {
            Files.createDirectories(variationDirectory);

            temporaryFile = Files.createTempFile(
                    variationDirectory,
                    "upload-",
                    ".png"
            );

            boolean written = ImageIO.write(
                    image,
                    "png",
                    temporaryFile.toFile()
            );

            if (!written) {
                throw new ApiException("Could not encode image", 500);
            }

            Files.move(
                    temporaryFile,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
            );

            return filename;

        } catch (IOException exception) {
            throw new ApiException("Could not store variation image", 500);

        } finally {
            if (temporaryFile != null) {
                try {
                    Files.deleteIfExists(temporaryFile);
                } catch (IOException ignored) {
                    // Cleanup failure must not replace the original result.
                }
            }
        }
    }

    @Override
    public void deleteVariationImages(UUID productId, UUID variationId) {

        Path directory = productDirectory
                .resolve(productId.toString())
                .resolve("variations")
                .resolve(variationId.toString());

        if (!Files.exists(directory)) {
            return;
        }

        try {
            java.util.List<Path> files;

            try (java.util.stream.Stream<Path> entries =
                         Files.list(directory)) {
                files = entries.toList();
            }

            for (Path file : files) {
                Files.deleteIfExists(file);
            }

            Files.deleteIfExists(directory);

        } catch (IOException exception) {
            throw new ApiException(
                    "Could not clean up variation images",
                    500
            );
        }
    }

    @Override
    public void deleteVariationImage(
            UUID productId,
            UUID variationId,
            String filename
    ) {
        if (filename == null || filename.isBlank()) {
            return;
        }

        Path directory = productDirectory
                .resolve(productId.toString())
                .resolve("variations")
                .resolve(variationId.toString())
                .toAbsolutePath()
                .normalize();

        Path imagePath = directory
                .resolve(filename)
                .normalize();

        if (!directory.equals(imagePath.getParent())) {
            throw new ApiException("Invalid image filename", 400);
        }

        try {
            Files.deleteIfExists(imagePath);
        } catch (IOException exception) {
            throw new ApiException(
                    "Could not delete variation image",
                    500
            );
        }
    }

    @Override
    public Resource getVariationImage(
            UUID productId,
            UUID variationId,
            String filename
    ) {
        if (filename == null || filename.isBlank()) {
            throw new ApiException("Variation image not found", 404);
        }

        Path directory = productDirectory
                .resolve(productId.toString())
                .resolve("variations")
                .resolve(variationId.toString())
                .toAbsolutePath()
                .normalize();

        Path imagePath = directory.resolve(filename).normalize();

        if (!directory.equals(imagePath.getParent())) {
            throw new ApiException("Invalid image filename", 400);
        }

        if (!Files.isRegularFile(imagePath)
                || !Files.isReadable(imagePath)) {
            throw new ApiException("Variation image not found", 404);
        }

        return new FileSystemResource(imagePath);
    }

    @Override
    public List<String> getSecondaryImageNames(
            UUID productId,
            UUID variationId
    ) {
        Path directory = productDirectory
                .resolve(productId.toString())
                .resolve("variations")
                .resolve(variationId.toString());

        if (!Files.exists(directory)) {
            return List.of();
        }

        String uuidPattern =
                "[0-9a-fA-F]{8}-"
                        + "[0-9a-fA-F]{4}-"
                        + "[0-9a-fA-F]{4}-"
                        + "[0-9a-fA-F]{4}-"
                        + "[0-9a-fA-F]{12}";

        Pattern secondaryFilename = Pattern.compile(
                Pattern.quote(variationId.toString())
                        + "-(?:secondary-)?"
                        + uuidPattern
                        + "\\.png"
        );

        try (Stream<Path> files = Files.list(directory)) {
            return files
                    .filter(path ->
                            Files.isRegularFile(
                                    path,
                                    LinkOption.NOFOLLOW_LINKS
                            ))
                    .map(path -> path.getFileName().toString())
                    .filter(filename ->
                            secondaryFilename.matcher(filename).matches())
                    .sorted()
                    .toList();

        } catch (IOException exception) {
            throw new ApiException(
                    "Could not list variation images",
                    500
            );
        }
    }
}