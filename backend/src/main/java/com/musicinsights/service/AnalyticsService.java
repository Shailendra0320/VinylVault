package com.musicinsights.service;

import com.musicinsights.dto.AnalyticsDtos;
import com.musicinsights.entity.User;
import com.musicinsights.repository.LibraryAlbumRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final LibraryAlbumRepository libraryAlbumRepository;
    private final CurrentUserService currentUserService;

    @Transactional(readOnly = true)
    public AnalyticsDtos.AnalyticsResponse getAnalytics() {
        User user = currentUserService.requireCurrentUser();

        List<AnalyticsDtos.NamedCount> byGenre = libraryAlbumRepository.countByGenre(user).stream()
                .map(row -> new AnalyticsDtos.NamedCount((String) row[0], (Long) row[1]))
                .toList();

        List<AnalyticsDtos.NamedCount> byArtist = libraryAlbumRepository.countByArtist(user).stream()
                .limit(10)
                .map(row -> new AnalyticsDtos.NamedCount((String) row[0], (Long) row[1]))
                .toList();

        List<AnalyticsDtos.YearCount> byYear = libraryAlbumRepository.countByReleaseYear(user).stream()
                .map(row -> new AnalyticsDtos.YearCount(((Number) row[0]).intValue(), (Long) row[1]))
                .toList();

        List<AnalyticsDtos.RatingCount> byRating = libraryAlbumRepository.countByRating(user).stream()
                .map(row -> new AnalyticsDtos.RatingCount(((Number) row[0]).intValue(), (Long) row[1]))
                .toList();

        List<Integer> trackCounts = libraryAlbumRepository.findTrackCounts(user);

        return AnalyticsDtos.AnalyticsResponse.builder()
                .totalAlbums(libraryAlbumRepository.countByUser(user))
                .averageRating(libraryAlbumRepository.averageRating(user))
                .albumsByGenre(byGenre)
                .albumsByArtist(byArtist)
                .releasesByYear(byYear)
                .ratingDistribution(byRating)
                .trackCountHistogram(buildTrackHistogram(trackCounts))
                .build();
    }

    private List<AnalyticsDtos.HistogramBin> buildTrackHistogram(List<Integer> trackCounts) {
        int[] buckets = new int[5]; // 1-5, 6-10, 11-15, 16-20, 21+
        for (Integer count : trackCounts) {
            if (count == null || count <= 0) {
                continue;
            }
            if (count <= 5) {
                buckets[0]++;
            } else if (count <= 10) {
                buckets[1]++;
            } else if (count <= 15) {
                buckets[2]++;
            } else if (count <= 20) {
                buckets[3]++;
            } else {
                buckets[4]++;
            }
        }

        List<AnalyticsDtos.HistogramBin> bins = new ArrayList<>();
        bins.add(new AnalyticsDtos.HistogramBin("1–5", buckets[0]));
        bins.add(new AnalyticsDtos.HistogramBin("6–10", buckets[1]));
        bins.add(new AnalyticsDtos.HistogramBin("11–15", buckets[2]));
        bins.add(new AnalyticsDtos.HistogramBin("16–20", buckets[3]));
        bins.add(new AnalyticsDtos.HistogramBin("21+", buckets[4]));
        return bins;
    }
}
