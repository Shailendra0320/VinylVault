package com.musicinsights.service;

import com.musicinsights.client.ItunesClient;
import com.musicinsights.dto.SearchDtos;
import com.musicinsights.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SearchService {

    private final ItunesClient itunesClient;

    public SearchDtos.SearchResponse search(String query, String type, Integer limit) {
        if (query == null || query.isBlank()) {
            throw new ApiException("query parameter is required", HttpStatus.BAD_REQUEST);
        }

        String entity = mapEntity(type);
        int cappedLimit = limit == null ? 25 : Math.min(Math.max(limit, 1), 50);
        return itunesClient.search(query.trim(), entity, cappedLimit);
    }

    private String mapEntity(String type) {
        if (type == null || type.isBlank() || "album".equalsIgnoreCase(type)) {
            return "album";
        }
        // Focus entity is albums; still accept type for API contract
        if ("song".equalsIgnoreCase(type) || "artist".equalsIgnoreCase(type)) {
            throw new ApiException(
                    "This deployment focuses on albums. Use type=album.",
                    HttpStatus.BAD_REQUEST);
        }
        throw new ApiException("Unsupported type. Use album.", HttpStatus.BAD_REQUEST);
    }
}
