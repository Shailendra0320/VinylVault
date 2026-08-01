package com.musicinsights.dto;

import lombok.Builder;

import java.util.List;

public final class SearchDtos {

    private SearchDtos() {}

    @Builder
    public record AlbumSearchResult(
            Long appleCatalogId,
            String title,
            String artistName,
            String genre,
            String releaseDate,
            Integer trackCount,
            String artworkUrl,
            Double price,
            String currency
    ) {}

    public record SearchResponse(int resultCount, List<AlbumSearchResult> results) {}
}
