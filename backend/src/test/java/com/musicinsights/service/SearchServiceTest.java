package com.musicinsights.service;

import com.musicinsights.client.ItunesClient;
import com.musicinsights.dto.SearchDtos;
import com.musicinsights.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock
    private ItunesClient itunesClient;

    private SearchService searchService;

    @BeforeEach
    void setUp() {
        searchService = new SearchService(itunesClient);
    }

    @Test
    void search_requiresQuery() {
        ApiException ex = assertThrows(ApiException.class, () -> searchService.search("  ", "album", 10));
        assertEquals(400, ex.getStatus().value());
    }

    @Test
    void search_rejectsUnsupportedType() {
        ApiException ex = assertThrows(ApiException.class, () -> searchService.search("coldplay", "song", 10));
        assertTrue(ex.getMessage().contains("albums"));
    }

    @Test
    void search_capsLimitAndDelegates() {
        SearchDtos.SearchResponse expected = new SearchDtos.SearchResponse(1, List.of(
                SearchDtos.AlbumSearchResult.builder()
                        .appleCatalogId(1L)
                        .title("Parachutes")
                        .artistName("Coldplay")
                        .build()
        ));
        when(itunesClient.search(eq("coldplay"), eq("album"), eq(50))).thenReturn(expected);

        SearchDtos.SearchResponse result = searchService.search("coldplay", "album", 200);

        assertEquals(1, result.resultCount());
        verify(itunesClient).search("coldplay", "album", 50);
    }
}
