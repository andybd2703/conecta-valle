package com.conectavalle.backend.publication.controller;

import com.conectavalle.backend.publication.dto.*;
import com.conectavalle.backend.publication.service.PublicationImageService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/v1/publications")
@RequiredArgsConstructor
public class PublicationImageController {

    private final PublicationImageService imageService;

    @GetMapping("/{publicationId}/images")
    public List<PublicationImageResponse> findPublic(
            @PathVariable Long publicationId) {

        return imageService.findPublic(publicationId);
    }

    @GetMapping("/mine/{publicationId}/images")
    public List<PublicationImageResponse> findMine(
            Authentication authentication,
            @PathVariable Long publicationId) {

        return imageService.findMine(
                authentication.getName(),
                publicationId);
    }

    @GetMapping("/{publicationId}/images/{imageId}")
    public ResponseEntity<byte[]> downloadPublic(
            @PathVariable Long publicationId,
            @PathVariable Long imageId) {

        return imageResponse(
                imageService.downloadPublic(publicationId, imageId),
                CacheControl.maxAge(Duration.ofHours(24)).cachePublic());
    }

    @GetMapping("/mine/{publicationId}/images/{imageId}")
    public ResponseEntity<byte[]> downloadMine(
            Authentication authentication,
            @PathVariable Long publicationId,
            @PathVariable Long imageId) {

        return imageResponse(
                imageService.downloadMine(
                        authentication.getName(),
                        publicationId,
                        imageId),
                CacheControl.noStore());
    }

    @PostMapping(
            value = "/{publicationId}/images",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PublicationImageResponse> upload(
            Authentication authentication,
            @PathVariable Long publicationId,
            @RequestParam("file") MultipartFile file) {

        var image = imageService.upload(
                authentication.getName(),
                publicationId,
                file);

        return ResponseEntity
                .created(URI.create(image.url()))
                .body(image);
    }

    @DeleteMapping("/{publicationId}/images/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            Authentication authentication,
            @PathVariable Long publicationId,
            @PathVariable Long imageId) {

        imageService.delete(
                authentication.getName(),
                publicationId,
                imageId);
    }

    private ResponseEntity<byte[]> imageResponse(
            PublicationImageContent image,
            CacheControl cacheControl) {

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(image.contentType()))
                .contentLength(image.bytes().length)
                .cacheControl(cacheControl)
                .body(image.bytes());
    }
}
