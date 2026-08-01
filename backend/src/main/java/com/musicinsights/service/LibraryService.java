package com.musicinsights.service;

import com.musicinsights.dto.LibraryDtos;
import com.musicinsights.entity.LibraryAlbum;
import com.musicinsights.entity.User;
import com.musicinsights.exception.ApiException;
import com.musicinsights.repository.LibraryAlbumRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LibraryService {

    private final LibraryAlbumRepository libraryAlbumRepository;
    private final CurrentUserService currentUserService;

    @Transactional(readOnly = true)
    public LibraryDtos.PageResponse<LibraryDtos.LibraryAlbumResponse> list(int page, int size) {
        User user = currentUserService.requireCurrentUser();
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        Page<LibraryAlbum> result = libraryAlbumRepository.findByUserOrderByCreatedAtDesc(
                user, PageRequest.of(safePage, safeSize));

        return new LibraryDtos.PageResponse<>(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional
    public LibraryDtos.LibraryAlbumResponse create(LibraryDtos.CreateRequest request) {
        User user = currentUserService.requireCurrentUser();

        if (libraryAlbumRepository.existsByUserAndAppleCatalogId(user, request.getAppleCatalogId())) {
            throw new ApiException("Album already exists in your library", HttpStatus.CONFLICT);
        }

        LibraryAlbum album = LibraryAlbum.builder()
                .user(user)
                .appleCatalogId(request.getAppleCatalogId())
                .title(request.getTitle().trim())
                .artistName(request.getArtistName().trim())
                .genre(blankToNull(request.getGenre()))
                .releaseDate(request.getReleaseDate())
                .trackCount(request.getTrackCount())
                .artworkUrl(blankToNull(request.getArtworkUrl()))
                .userRating(request.getUserRating())
                .userNotes(blankToNull(request.getUserNotes()))
                .build();

        return toResponse(libraryAlbumRepository.save(album));
    }

    @Transactional
    public LibraryDtos.LibraryAlbumResponse update(Long id, LibraryDtos.UpdateRequest request) {
        User user = currentUserService.requireCurrentUser();
        LibraryAlbum album = libraryAlbumRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ApiException("Library item not found", HttpStatus.NOT_FOUND));

        if (request.getUserRating() != null) {
            album.setUserRating(request.getUserRating());
        }
        if (request.getUserNotes() != null) {
            album.setUserNotes(request.getUserNotes().isBlank() ? null : request.getUserNotes().trim());
        }

        return toResponse(libraryAlbumRepository.save(album));
    }

    @Transactional
    public void delete(Long id) {
        User user = currentUserService.requireCurrentUser();
        LibraryAlbum album = libraryAlbumRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ApiException("Library item not found", HttpStatus.NOT_FOUND));
        libraryAlbumRepository.delete(album);
    }

    private LibraryDtos.LibraryAlbumResponse toResponse(LibraryAlbum album) {
        return LibraryDtos.LibraryAlbumResponse.builder()
                .id(album.getId())
                .appleCatalogId(album.getAppleCatalogId())
                .title(album.getTitle())
                .artistName(album.getArtistName())
                .genre(album.getGenre())
                .releaseDate(album.getReleaseDate())
                .trackCount(album.getTrackCount())
                .artworkUrl(album.getArtworkUrl())
                .userRating(album.getUserRating())
                .userNotes(album.getUserNotes())
                .createdAt(album.getCreatedAt())
                .updatedAt(album.getUpdatedAt())
                .build();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
