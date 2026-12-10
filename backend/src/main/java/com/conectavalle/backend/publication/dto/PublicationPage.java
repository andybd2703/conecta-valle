package com.conectavalle.backend.publication.dto;

import org.springframework.data.domain.Page;
import java.util.List;

public record PublicationPage(
        List<PublicationResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public static PublicationPage from(
            Page<PublicationResponse> result
    ) {
        return new PublicationPage(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast()
        );
    }
}
