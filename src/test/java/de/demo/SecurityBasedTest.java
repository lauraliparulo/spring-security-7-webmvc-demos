package de.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import de.demo.controller.HomeController;
import de.demo.service.AlbumService;

@WebMvcTest(controllers = HomeController.class)
public class SecurityBasedTest {

  @Autowired MockMvc mvc;

  @MockitoBean AlbumService albumService;

  @Test
  void unauthUserShouldNotAccessHomePage() throws Exception {
    mvc //
    .perform(get("/")) //
      .andExpect(status().isUnauthorized());
  }

  @Test
  @WithMockUser(username = "alice", roles = "USER")
  void authUserShouldAccessHomePage() throws Exception {
    mvc //
      .perform(get("/").with(csrf().asHeader())) //
      .andExpect(status().isOk());
  }

  @Test
  @WithMockUser(username = "alice", roles = "ADMIN")
  void adminShouldAccessHomePage() throws Exception {
    mvc //
    .perform(get("/").with(csrf().asHeader()))  //
      .andExpect(status().isOk());
  }
}
