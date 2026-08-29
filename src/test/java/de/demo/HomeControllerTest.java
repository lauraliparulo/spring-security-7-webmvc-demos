package de.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import de.demo.controller.HomeController;

@WebMvcTest(controllers = HomeController.class)
public class HomeControllerTest {

  @Autowired MockMvc mvc;

  @Test
  @WithMockUser
  void homePageShowsTheAuthorizationServerEndpoints() throws Exception {
    String html = mvc.perform( //
      get("/").with(csrf().asHeader()))   //
      .andExpect(status().isOk()) //
      .andExpect( //
        content().string( //
          containsString("Spring Authorization Server Demo"))) //
      .andExpect( //
        content().string( //
          containsString("Welcome, <strong>user</strong>!"))) //
      .andReturn() //
      .getResponse().getContentAsString();

    assertThat(html).contains( //
      "/.well-known/openid-configuration", //
      "/oauth2/token", //
      "/oauth2/jwks");
  }
}
