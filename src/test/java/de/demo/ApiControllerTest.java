package de.demo;

import static org.hamcrest.Matchers.is;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import de.demo.controller.ApiController;
import de.demo.entity.album.AlbumEntity;
import de.demo.entity.album.NewAlbumDTO;
import de.demo.service.AlbumService;

@WebMvcTest(controllers = ApiController.class)
public class ApiControllerTest {

  @Autowired MockMvc mvc;

  @MockitoBean AlbumService albumService;

  @Test
  @WithMockUser(username = "alice", roles = "USER")
  void createAlbumShouldAssignTheAuthenticatedUserAsOwner() throws Exception {
    AlbumEntity album = new AlbumEntity("Def Leppard", "Hysteria", 1987, "rock", "alice");
    when(albumService.create(any(NewAlbumDTO.class), any())).thenReturn(album);

    mvc.perform(post("/api/albums")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"artist\":\"Def Leppard\",\"title\":\"Hysteria\",\"yearOfRelease\":1987,\"genre\":\"rock\"}")
        .with(csrf()))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.username", is("alice")));

    verify(albumService).create(new NewAlbumDTO("Def Leppard", "Hysteria", 1987, "rock"), "alice");
  }

  @Test
  @WithMockUser(username = "alice", roles = "USER")
  void shareAlbumShouldDelegateToService() throws Exception {
    mvc.perform(post("/api/albums/7/share")
        .param("user", "bob")
        .param("perm", "READ")
        .with(csrf()))
      .andExpect(status().isNoContent());

    verify(albumService).share(7L, "bob", "READ");
  }

  @Test
  @WithMockUser(username = "bob", roles = "USER")
  void getAlbumByIdShouldReturnEntity() throws Exception {
    AlbumEntity album = new AlbumEntity("Def Leppard", "Hysteria", 1987, "rock", "alice");
    album.setId(7L);
    when(albumService.get(7L)).thenReturn(album);

    mvc.perform(get("/api/albums/7").with(csrf().asHeader()))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.id", is(7)))
      .andExpect(jsonPath("$.title", is("Hysteria")))
      .andExpect(jsonPath("$.artist", is("Def Leppard")));
  }

  @Test
  @WithMockUser(username = "carol", roles = "USER")
  void updateAlbumShouldUsePathId() throws Exception {
    AlbumEntity updated = new AlbumEntity("Def Leppard", "Hysteria (remaster)", 1987, "rock", "alice");
    updated.setId(7L);
    when(albumService.update(any(AlbumEntity.class))).thenReturn(updated);

    mvc.perform(put("/api/albums/7")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"id\":999,\"artist\":\"Def Leppard\",\"title\":\"Hysteria (remaster)\",\"yearOfRelease\":1987,\"genre\":\"rock\",\"username\":\"alice\"}")
        .with(csrf()))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.id", is(7)))
      .andExpect(jsonPath("$.title", is("Hysteria (remaster)")));

    verify(albumService).update(org.mockito.ArgumentMatchers.argThat(album -> album.getId().equals(7L)));
  }

  @Test
  @WithMockUser(username = "alice", roles = "USER")
  void deleteAlbumShouldDelegateToService() throws Exception {
    mvc.perform(delete("/api/albums/7").with(csrf()))
      .andExpect(status().isNoContent());

    verify(albumService).delete(7L);
  }
}
