package com.musicinsights.repository;

import com.musicinsights.entity.LibraryAlbum;
import com.musicinsights.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LibraryAlbumRepository extends JpaRepository<LibraryAlbum, Long> {

    Page<LibraryAlbum> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    List<LibraryAlbum> findByUserOrderByCreatedAtDesc(User user);

    Optional<LibraryAlbum> findByIdAndUser(Long id, User user);

    boolean existsByUserAndAppleCatalogId(User user, Long appleCatalogId);

    long countByUser(User user);

    @Query("SELECT COALESCE(a.genre, 'Unknown'), COUNT(a) FROM LibraryAlbum a WHERE a.user = :user GROUP BY COALESCE(a.genre, 'Unknown') ORDER BY COUNT(a) DESC")
    List<Object[]> countByGenre(@Param("user") User user);

    @Query("SELECT a.artistName, COUNT(a) FROM LibraryAlbum a WHERE a.user = :user GROUP BY a.artistName ORDER BY COUNT(a) DESC")
    List<Object[]> countByArtist(@Param("user") User user);

    @Query("SELECT YEAR(a.releaseDate), COUNT(a) FROM LibraryAlbum a WHERE a.user = :user AND a.releaseDate IS NOT NULL GROUP BY YEAR(a.releaseDate) ORDER BY YEAR(a.releaseDate)")
    List<Object[]> countByReleaseYear(@Param("user") User user);

    @Query("SELECT a.userRating, COUNT(a) FROM LibraryAlbum a WHERE a.user = :user AND a.userRating IS NOT NULL GROUP BY a.userRating ORDER BY a.userRating")
    List<Object[]> countByRating(@Param("user") User user);

    @Query("SELECT a.trackCount FROM LibraryAlbum a WHERE a.user = :user AND a.trackCount IS NOT NULL")
    List<Integer> findTrackCounts(@Param("user") User user);

    @Query("SELECT AVG(a.userRating) FROM LibraryAlbum a WHERE a.user = :user AND a.userRating IS NOT NULL")
    Double averageRating(@Param("user") User user);
}
