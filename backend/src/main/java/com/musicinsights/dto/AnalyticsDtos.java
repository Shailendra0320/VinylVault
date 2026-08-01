package com.musicinsights.dto;

import lombok.Builder;

import java.util.List;
import java.util.Map;

public final class AnalyticsDtos {

    private AnalyticsDtos() {}

    public record NamedCount(String name, long count) {}

    public record YearCount(int year, long count) {}

    public record RatingCount(int rating, long count) {}

    public record HistogramBin(String range, long count) {}

    @Builder
    public record AnalyticsResponse(
            long totalAlbums,
            Double averageRating,
            List<NamedCount> albumsByGenre,
            List<NamedCount> albumsByArtist,
            List<YearCount> releasesByYear,
            List<RatingCount> ratingDistribution,
            List<HistogramBin> trackCountHistogram
    ) {}

    @Builder
    public record InsightResponse(
            String summary,
            List<String> highlights,
            List<String> recommendations,
            Map<String, Object> signals
    ) {}
}
