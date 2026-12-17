package com.conectavalle.backend.publication.service;

import com.conectavalle.backend.publication.dto.PublicationImageContent;
import com.conectavalle.backend.publication.exception.PublicationException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;

@Component
public class PublicationImageValidator {

    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final int MAX_DIMENSION = 4096;
    private static final long MAX_PIXELS = 12_000_000L;

    public PublicationImageContent validate(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw invalid("Debes seleccionar una imagen.");
        }

        if (file.getSize() > MAX_BYTES) {
            throw new PublicationException(
                    HttpStatus.valueOf(413),
                    "La imagen supera el límite de 5 MiB.");
        }

        try (var source = file.getInputStream(); var input = new MemoryCacheImageInputStream(
                source)) {

            var readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw unsupported();
            }

            var reader = readers.next();

            try {

                reader.setInput(input, true, true);

                String format = reader.getFormatName()
                        .toLowerCase(Locale.ROOT);

                boolean jpeg = format.equals("jpeg")
                        || format.equals("jpg");

                boolean png = format.equals("png");

                if (!jpeg && !png) {
                    throw unsupported();
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width < 1 || height < 1
                        || width > MAX_DIMENSION
                        || height > MAX_DIMENSION
                        || (long) width * height > MAX_PIXELS) {

                    throw invalid(
                            "Las dimensiones de la imagen superan el límite.");
                }

                BufferedImage decoded = reader.read(0);

                BufferedImage normalized = new BufferedImage(
                        width,
                        height,
                        jpeg
                                ? BufferedImage.TYPE_INT_RGB
                                : BufferedImage.TYPE_INT_ARGB);

                var graphics = normalized.createGraphics();

                try {
                    graphics.drawImage(decoded, 0, 0, null);
                } finally {
                    graphics.dispose();
                    decoded.flush();
                }

                try (var output = new ByteArrayOutputStream()) {

                    boolean written = ImageIO.write(
                            normalized,
                            jpeg ? "jpeg" : "png",
                            output);

                    if (!written) {
                        throw unsupported();
                    }

                    byte[] bytes = output.toByteArray();

                    if (bytes.length == 0 || bytes.length > MAX_BYTES) {
                        throw new PublicationException(
                                HttpStatus.valueOf(413),
                                "La imagen procesada supera los 5 MiB.");
                    }

                    return new PublicationImageContent(
                            bytes,
                            jpeg ? "image/jpeg" : "image/png");

                } finally {
                    normalized.flush();
                }

            } finally {
                reader.dispose();
            }

        } catch (IOException | IllegalArgumentException ex) {

            throw invalid("La imagen está dañada o no es válida.");
        }
    }

    private PublicationException invalid(String message) {

        return new PublicationException(
                HttpStatus.BAD_REQUEST, message);
    }

    private PublicationException unsupported() {

        return new PublicationException(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Solo se permiten imágenes JPEG y PNG.");
    }
}
