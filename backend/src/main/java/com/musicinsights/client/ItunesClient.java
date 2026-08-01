package com.musicinsights.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.musicinsights.config.ItunesProperties;
import com.musicinsights.dto.SearchDtos;
import com.musicinsights.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ItunesClient {

    private final RestClient.Builder restClientBuilder;
    private final ItunesProperties properties;
    private final ObjectMapper objectMapper;

    @Cacheable(value = "itunesSearch", key = "#term + '-' + #entity + '-' + #limit")
    public SearchDtos.SearchResponse search(String term, String entity, int limit) {
        String url = UriComponentsBuilder
                .fromUriString(properties.baseUrl() + properties.searchPath())
                .queryParam("term", term)
                .queryParam("entity", entity)
                .queryParam("limit", limit)
                .queryParam("media", "music")
                .build()
                .toUriString();

        try {
            ItunesApiResponse response = fetch(url);
            if (response == null || response.results == null) {
                return new SearchDtos.SearchResponse(0, List.of());
            }

            List<SearchDtos.AlbumSearchResult> results = new ArrayList<>();
            for (ItunesResult r : response.results) {
                if (r.collectionId == null || r.collectionName == null) {
                    continue;
                }
                results.add(SearchDtos.AlbumSearchResult.builder()
                        .appleCatalogId(r.collectionId)
                        .title(r.collectionName)
                        .artistName(r.artistName != null ? r.artistName : "Unknown Artist")
                        .genre(r.primaryGenreName)
                        .releaseDate(r.releaseDate)
                        .trackCount(r.trackCount)
                        .artworkUrl(upgradeArtwork(r.artworkUrl100))
                        .price(r.collectionPrice)
                        .currency(r.currency)
                        .build());
            }
            return new SearchDtos.SearchResponse(results.size(), results);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException("Failed to reach iTunes Search API: " + ex.getMessage(),
                    HttpStatus.BAD_GATEWAY);
        }
    }

    public SearchDtos.AlbumSearchResult lookupAlbum(Long collectionId) {
        String url = UriComponentsBuilder
                .fromUriString(properties.baseUrl() + properties.lookupPath())
                .queryParam("id", collectionId)
                .queryParam("entity", "album")
                .build()
                .toUriString();

        try {
            ItunesApiResponse response = fetch(url);
            if (response == null || response.results == null) {
                return null;
            }

            return response.results.stream()
                    .filter(r -> collectionId.equals(r.collectionId))
                    .findFirst()
                    .map(r -> SearchDtos.AlbumSearchResult.builder()
                            .appleCatalogId(r.collectionId)
                            .title(r.collectionName)
                            .artistName(r.artistName)
                            .genre(r.primaryGenreName)
                            .releaseDate(r.releaseDate)
                            .trackCount(r.trackCount)
                            .artworkUrl(upgradeArtwork(r.artworkUrl100))
                            .price(r.collectionPrice)
                            .currency(r.currency)
                            .build())
                    .orElse(null);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException("Failed to look up album on iTunes", HttpStatus.BAD_GATEWAY);
        }
    }

    private ItunesApiResponse fetch(String url) throws Exception {
        // iTunes often returns Content-Type: text/javascript — parse body as String
        String body = restClientBuilder.build()
                .get()
                .uri(url)
                .retrieve()
                .body(String.class);

        if (body == null || body.isBlank()) {
            return null;
        }
        // Strip BOM if present
        if (body.charAt(0) == '\uFEFF') {
            body = body.substring(1);
        }
        return objectMapper.readValue(body.trim(), ItunesApiResponse.class);
    }

    private String upgradeArtwork(String url) {
        if (url == null) {
            return null;
        }
        return url.replace("100x100bb", "300x300bb");
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class ItunesApiResponse {
        public int resultCount;
        public List<ItunesResult> results;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class ItunesResult {
        public String wrapperType;
        public Long collectionId;
        public String collectionName;
        public String artistName;
        public String primaryGenreName;
        public String releaseDate;
        public Integer trackCount;
        public String artworkUrl100;
        public Double collectionPrice;
        public String currency;
    }
}
