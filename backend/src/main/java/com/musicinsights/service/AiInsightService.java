package com.musicinsights.service;

import com.musicinsights.client.ItunesClient;
import com.musicinsights.dto.AnalyticsDtos;
import com.musicinsights.dto.SearchDtos;
import com.musicinsights.entity.LibraryAlbum;
import com.musicinsights.entity.User;
import com.musicinsights.repository.LibraryAlbumRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI Feature: Trend Summary + personalized album recommendations.
 * Uses library composition signals (genre, era, artist concentration, ratings)
 * to generate a natural-language taste profile and suggest related albums
 * via the iTunes Search API — no external LLM key required for demo reliability.
 */
@Service
@RequiredArgsConstructor
public class AiInsightService {

    private final LibraryAlbumRepository libraryAlbumRepository;
    private final CurrentUserService currentUserService;
    private final ItunesClient itunesClient;

    @Transactional(readOnly = true)
    public AnalyticsDtos.InsightResponse generateInsights() {
        User user = currentUserService.requireCurrentUser();
        List<LibraryAlbum> albums = libraryAlbumRepository.findByUserOrderByCreatedAtDesc(user);

        if (albums.isEmpty()) {
            return AnalyticsDtos.InsightResponse.builder()
                    .summary("Your library is empty. Search and save a few albums to unlock taste insights and recommendations.")
                    .highlights(List.of("Add at least 3–5 albums for meaningful trends."))
                    .recommendations(List.of())
                    .signals(Map.of("albumCount", 0))
                    .build();
        }

        Map<String, Long> genreCounts = albums.stream()
                .collect(Collectors.groupingBy(
                        a -> a.getGenre() == null || a.getGenre().isBlank() ? "Unknown" : a.getGenre(),
                        Collectors.counting()));

        Map<String, Long> artistCounts = albums.stream()
                .collect(Collectors.groupingBy(LibraryAlbum::getArtistName, Collectors.counting()));

        Map<Integer, Long> decadeCounts = albums.stream()
                .filter(a -> a.getReleaseDate() != null)
                .collect(Collectors.groupingBy(
                        a -> (a.getReleaseDate().getYear() / 10) * 10,
                        Collectors.counting()));

        String topGenre = topKey(genreCounts);
        String topArtist = topKey(artistCounts);
        Integer topDecade = decadeCounts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);

        double avgRating = albums.stream()
                .map(LibraryAlbum::getUserRating)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0);

        long ratedCount = albums.stream().filter(a -> a.getUserRating() != null).count();
        double genreEntropy = shannonEntropy(genreCounts.values());
        boolean diverse = genreEntropy > 1.5 || genreCounts.size() >= 4;

        List<String> highlights = new ArrayList<>();
        highlights.add(String.format("Library size: %d albums across %d genres.", albums.size(), genreCounts.size()));
        if (topGenre != null) {
            highlights.add(String.format("Dominant genre: %s (%d albums, %.0f%% of library).",
                    topGenre, genreCounts.get(topGenre),
                    100.0 * genreCounts.get(topGenre) / albums.size()));
        }
        if (topArtist != null && artistCounts.get(topArtist) > 1) {
            highlights.add(String.format("Most collected artist: %s (%d albums).", topArtist, artistCounts.get(topArtist)));
        }
        if (topDecade != null) {
            highlights.add(String.format("Strongest era: the %ds.", topDecade));
        }
        if (ratedCount > 0) {
            highlights.add(String.format("Average personal rating: %.1f / 5 across %d rated albums.", avgRating, ratedCount));
        }
        highlights.add(diverse
                ? "Taste profile leans eclectic — genre spread is relatively wide."
                : "Taste profile is focused — you tend to stay within a tight genre lane.");

        String summary = buildSummary(albums.size(), topGenre, topArtist, topDecade, diverse, avgRating, ratedCount);

        List<String> recommendations = buildRecommendations(albums, topGenre, topArtist, topDecade);

        Map<String, Object> signals = new LinkedHashMap<>();
        signals.put("albumCount", albums.size());
        signals.put("genreCount", genreCounts.size());
        signals.put("topGenre", topGenre);
        signals.put("topArtist", topArtist);
        signals.put("topDecade", topDecade);
        signals.put("averageRating", ratedCount > 0 ? Math.round(avgRating * 10.0) / 10.0 : null);
        signals.put("genreDiversityScore", Math.round(genreEntropy * 100.0) / 100.0);

        return AnalyticsDtos.InsightResponse.builder()
                .summary(summary)
                .highlights(highlights)
                .recommendations(recommendations)
                .signals(signals)
                .build();
    }

    private String buildSummary(int count, String topGenre, String topArtist, Integer topDecade,
                                boolean diverse, double avgRating, long ratedCount) {
        StringBuilder sb = new StringBuilder();
        sb.append("Across ").append(count).append(" saved albums, your catalog ");
        if (diverse) {
            sb.append("reads as exploratory");
        } else {
            sb.append("reads as curated and intentional");
        }
        if (topGenre != null) {
            sb.append(", with a clear pull toward ").append(topGenre);
        }
        if (topDecade != null) {
            sb.append(" and a nostalgic lean into the ").append(topDecade).append("s");
        }
        sb.append(".");
        if (topArtist != null) {
            sb.append(" ").append(topArtist).append(" stands out as a recurring favorite.");
        }
        if (ratedCount > 0) {
            if (avgRating >= 4.2) {
                sb.append(" Your ratings are generous — you mostly keep albums you love.");
            } else if (avgRating <= 3.0) {
                sb.append(" Ratings suggest a critical ear; you save albums even when they don't fully land.");
            } else {
                sb.append(" Ratings are balanced, reflecting selective but open-minded collecting.");
            }
        }
        return sb.toString();
    }

    private List<String> buildRecommendations(List<LibraryAlbum> albums, String topGenre,
                                              String topArtist, Integer topDecade) {
        Set<Long> ownedIds = albums.stream()
                .map(LibraryAlbum::getAppleCatalogId)
                .collect(Collectors.toSet());
        Set<String> ownedTitles = albums.stream()
                .map(a -> normalize(a.getTitle() + "|" + a.getArtistName()))
                .collect(Collectors.toSet());

        List<String> seeds = new ArrayList<>();
        if (topGenre != null && !"Unknown".equals(topGenre)) {
            seeds.add(topGenre + " album");
        }
        if (topArtist != null) {
            seeds.add(topArtist);
        }
        if (topDecade != null) {
            seeds.add(topDecade + "s " + (topGenre != null ? topGenre : "rock") + " album");
        }
        if (seeds.isEmpty()) {
            seeds.add("classic album");
        }

        LinkedHashSet<String> recs = new LinkedHashSet<>();
        for (String seed : seeds) {
            try {
                SearchDtos.SearchResponse response = itunesClient.search(seed, "album", 8);
                for (SearchDtos.AlbumSearchResult r : response.results()) {
                    if (r.appleCatalogId() != null && ownedIds.contains(r.appleCatalogId())) {
                        continue;
                    }
                    String key = normalize(r.title() + "|" + r.artistName());
                    if (ownedTitles.contains(key)) {
                        continue;
                    }
                    String year = extractYear(r.releaseDate());
                    String line = String.format("%s — %s%s%s",
                            r.title(),
                            r.artistName(),
                            r.genre() != null ? " · " + r.genre() : "",
                            year != null ? " · " + year : "");
                    recs.add(line);
                    if (recs.size() >= 5) {
                        return new ArrayList<>(recs);
                    }
                }
            } catch (Exception ignored) {
                // Recommendation enrichment is best-effort
            }
        }
        if (recs.isEmpty()) {
            recs.add("Try searching for more albums in your top genre to grow the recommendation pool.");
        }
        return new ArrayList<>(recs);
    }

    private String topKey(Map<String, Long> counts) {
        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private double shannonEntropy(Collection<Long> values) {
        long total = values.stream().mapToLong(Long::longValue).sum();
        if (total == 0) {
            return 0;
        }
        double entropy = 0;
        for (Long v : values) {
            double p = (double) v / total;
            if (p > 0) {
                entropy -= p * (Math.log(p) / Math.log(2));
            }
        }
        return entropy;
    }

    private String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    private String extractYear(String releaseDate) {
        if (releaseDate == null || releaseDate.length() < 4) {
            return null;
        }
        try {
            return String.valueOf(LocalDate.parse(releaseDate.substring(0, 10)).getYear());
        } catch (Exception e) {
            return releaseDate.substring(0, 4);
        }
    }
}
