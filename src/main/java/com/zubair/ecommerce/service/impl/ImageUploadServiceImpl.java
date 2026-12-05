package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.ApiResponseDTO;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.service.ImageUploadService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.UUID;

@Service
public class ImageUploadServiceImpl implements ImageUploadService {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private static final long MAX_IMAGE_PIXELS = 12_000_000L;

    private final Path profileDirectory;

    public ImageUploadServiceImpl(
            @Value("${app.upload.profile-directory}") String directory
    ) {
        this.profileDirectory = Path.of(directory) /* converts string path into java path object */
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
                    StandardCopyOption.REPLACE_EXISTING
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

        try (ImageInputStream input =
                     ImageIO.createImageInputStream(file.getInputStream())) {

            if (input == null) {
                throw new ApiException("Could not read image", 400);
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw new ApiException(
                        "Please upload a valid JPEG or PNG image",
                        400
                );
            }

            ImageReader reader = readers.next();

            try {
                String format = reader.getFormatName();

                if (!format.equalsIgnoreCase("JPEG")
                        && !format.equalsIgnoreCase("PNG")) {
                    throw new ApiException(
                            "Only JPEG and PNG images are supported",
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
}