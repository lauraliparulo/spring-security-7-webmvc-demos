package de.demo.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import de.demo.entity.album.AlbumEntity;
import de.demo.entity.album.NewAlbumDTO;
import de.demo.service.AlbumService;

/**
 * REST API for albums, exposed under {@code /api/albums} and protected by the
 * OAuth2 resource server chain ({@link de.demo.config.ResourceServerConfig}).
 * Callers must present a valid JWT with the appropriate scope:
 * {@code albums.read} to read and {@code albums.write} to create.
 */
@RestController
public class ApiController {

  private final AlbumService albumService;

  public ApiController(AlbumService albumService) {
    this.albumService = albumService;
  }

  @GetMapping("/api/albums")
  @PreAuthorize("hasAuthority('SCOPE_albums.read')")
  public List<AlbumEntity> all() {
    return albumService.getAlbums();
  }

  @PostMapping("/api/albums")
  @PreAuthorize("hasAuthority('SCOPE_albums.write')")
  public AlbumEntity newVideo(@RequestBody NewAlbumDTO newAlbum) {
    return albumService.create(newAlbum,null);
  }
}
