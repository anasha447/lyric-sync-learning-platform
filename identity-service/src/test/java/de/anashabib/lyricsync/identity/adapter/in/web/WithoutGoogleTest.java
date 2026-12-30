package de.anashabib.lyricsync.identity.adapter.in.web;

import de.anashabib.lyricsync.identity.application.port.in.GoogleSignInUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GoogleController.class)
@Import({WebSecurityConfig.class, GoogleReturn.class, AuthCookies.class})
class WithoutGoogleTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean GoogleSignInUseCase google;

    @Test
    void theButtonIsHiddenAndItsAddressDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/auth/options")).andExpect(status().isOk()).andExpect(content().json("{\"google\": false}"));
        mockMvc.perform(get("/api/auth/google")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/auth/google/callback?code=a&state=b")).andExpect(status().isNotFound());
    }

    @Test
    void halfASettingStopsTheStart() {
        assertThatThrownBy(() -> new GoogleSettings("an-id", "", "", "", "", "")).hasMessageContaining("GOOGLE_CLIENT_SECRET");
    }
}
