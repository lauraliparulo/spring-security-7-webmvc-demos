package de.demo.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Minimal REST API for albums.
 *
 * <p>All endpoints under {@code /api/albums} are protected by the OAuth2
 * resource server chain: callers must supply a valid JWT with the
 * {@code albums.read} scope.</p>
 *
 * <p>This controller deliberately avoids a JPA dependency so the demo module
 * compiles and runs without extra setup. Wire it to your existing
 * {@code AlbumRepository} / {@code AlbumService} as needed.</p>
 */
@RestController
@RequestMapping("/api/albums")
public class AlbumApiController {

    // Stub data – replace with service/repository calls
    private static final List<Map<String, String>> ALBUMS = List.of(
        Map.of("id", "1", "title", "Abbey Road",       "artist", "The Beatles"),
        Map.of("id", "2", "title", "Kind of Blue",     "artist", "Miles Davis"),
        Map.of("id", "3", "title", "Dark Side of the Moon", "artist", "Pink Floyd")
    );

    /**
     * Returns all albums. Requires the {@code albums.read} scope (enforced at
     * the filter-chain level by {@code ResourceServerConfig} and additionally
     * here via {@code @PreAuthorize}).
     */
    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_albums.read')")
    public ResponseEntity<List<Map<String, String>>> getAlbums() {
        return ResponseEntity.ok(ALBUMS);
    }

    /**
     * Returns a single album by id.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_albums.read')")
    public ResponseEntity<Map<String, String>> getAlbum(@PathVariable String id) {
        return ALBUMS.stream()
            .filter(a -> a.get("id").equals(id))
            .findFirst()
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }
}
