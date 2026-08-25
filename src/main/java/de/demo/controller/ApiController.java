package de.demo.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import de.demo.entity.album.AlbumEntity;
import de.demo.entity.album.NewAlbumDTO;
import de.demo.service.AlbumService;

@RestController
public class ApiController {

  private final AlbumService albumService;

  public ApiController(AlbumService albumService) {
    this.albumService = albumService;
  }

  @GetMapping("/api/albums")
  public List<AlbumEntity> all() {
    return albumService.getAlbums();
  }

  @GetMapping("/api/albums/{id}")
  public AlbumEntity one(@PathVariable("id") Long id) {
    return albumService.get(id);
  }

  @PostMapping("/api/albums")
  public AlbumEntity newVideo(@RequestBody NewAlbumDTO newAlbum, Authentication authentication) {
    // The owning user is required so the album's ACL is created for the caller.
    return albumService.create(newAlbum, authentication.getName());
  }

  @PutMapping("/api/albums/{id}")
  public AlbumEntity updateAlbum(@PathVariable("id") Long id, @RequestBody AlbumEntity album) {
    album.setId(id);
    return albumService.update(album);
  }

  @DeleteMapping("/api/albums/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteAlbum(@PathVariable("id") Long id) {
    albumService.delete(id);
  }

  @PostMapping("/api/albums/{id}/share")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void shareAlbum(@PathVariable("id") Long id,
                         @RequestParam("user") String username,
                         @RequestParam("perm") String permission) {
    albumService.share(id, username, permission);
  }
}
