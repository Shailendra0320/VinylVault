package com.musicinsights.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;

public final class LibraryDtos {

    private LibraryDtos() {}

    @Data
    public static class CreateRequest {
        @NotNull
        private Long appleCatalogId;

        @NotBlank
        @Size(max = 500)
        private String title;

        @NotBlank
        @Size(max = 300)
        private String artistName;

        @Size(max = 120)
        private String genre;

        private LocalDate releaseDate;

        @Min(0)
        @Max(500)
        private Integer trackCount;

        @Size(max = 1000)
        private String artworkUrl;

        @Min(1)
        @Max(5)
        private Integer userRating;

        @Size(max = 2000)
        private String userNotes;
    }

    @Data
    public static class UpdateRequest {
        @Min(1)
        @Max(5)
        private Integer userRating;

        @Size(max = 2000)
        private String userNotes;
    }

    @Builder
    public record LibraryAlbumResponse(
            Long id,
            Long appleCatalogId,
            String title,
            String artistName,
            String genre,
            LocalDate releaseDate,
            Integer trackCount,
            String artworkUrl,
            Integer userRating,
            String userNotes,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record PageResponse<T>(
            java.util.List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {}
}
