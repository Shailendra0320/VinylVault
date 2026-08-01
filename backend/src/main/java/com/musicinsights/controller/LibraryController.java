package com.musicinsights.controller;

import com.musicinsights.dto.LibraryDtos;
import com.musicinsights.service.LibraryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/library")
@RequiredArgsConstructor
public class LibraryController {

    private final LibraryService libraryService;

    @GetMapping
    public LibraryDtos.PageResponse<LibraryDtos.LibraryAlbumResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return libraryService.list(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LibraryDtos.LibraryAlbumResponse create(@Valid @RequestBody LibraryDtos.CreateRequest request) {
        return libraryService.create(request);
    }

    @PutMapping("/{id}")
    public LibraryDtos.LibraryAlbumResponse update(
            @PathVariable Long id,
            @Valid @RequestBody LibraryDtos.UpdateRequest request
    ) {
        return libraryService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        libraryService.delete(id);
    }
}
