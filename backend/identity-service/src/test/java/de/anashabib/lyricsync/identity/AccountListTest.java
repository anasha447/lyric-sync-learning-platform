package de.anashabib.lyricsync.identity;

import de.anashabib.lyricsync.identity.application.port.in.GoogleSignInUseCase;
import de.anashabib.lyricsync.identity.application.port.in.dto.GoogleUser;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.net.URI;
import java.sql.Timestamp;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What an admin sees of all accounts. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AccountListTest {

    private static final String ACCOUNTS = "/api/auth/accounts";

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired MovableClock clock;
    @Autowired GoogleSignInUseCase google;

    private Cookie admin;

    @BeforeEach
    void anAdmin() throws Exception {
        jdbc.update("DELETE FROM identity.account");
        admin = signUp("admin@example.com");
        jdbc.update("UPDATE identity.account SET role = 'ADMIN', created_at = created_at - interval '1 year'");
    }

    @Test
    void showsHowPeopleSignInButNoSecrets() throws Exception {
        signUp("anna@example.com");
        google.signIn(new GoogleUser("google-ben", "ben@example.com", true), true);

        ask("?email=ben").andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].email").value("ben@example.com"))
                .andExpect(jsonPath("$.items[0].emailConfirmed").value(true))
                .andExpect(jsonPath("$.items[0].signsInWith", containsInAnyOrder("GOOGLE")))
                .andExpect(content().string(not(containsString("google-ben"))));
        ask("?email=ANNA@").andExpect(jsonPath("$.items[0].emailConfirmed").value(false))
                .andExpect(jsonPath("$.items[0].signsInWith", containsInAnyOrder("PASSWORD")))
                .andExpect(content().string(not(containsString("$2a$"))));

        ask("/" + idOf("anna@example.com")).andExpect(status().isOk()).andExpect(jsonPath("$.email").value("anna@example.com"));
        ask("/" + UUID.randomUUID()).andExpect(status().isNotFound());
    }

    @Test
    void comesInPagesWithTheNewestFirst() throws Exception {
        jdbc.update("""
                INSERT INTO identity.account (id, email, password_hash, role, created_at)
                SELECT gen_random_uuid(), 'user' || n || '@example.com', 'x', 'MEMBER', now() - n * interval '1 day' FROM generate_series(1, 24) n
                """);

        ask("").andExpect(jsonPath("$.totalItems").value(25)).andExpect(jsonPath("$.items.length()").value(20))
                .andExpect(jsonPath("$.items[0].email").value("user1@example.com"));
        ask("?page=1").andExpect(jsonPath("$.items.length()").value(5)).andExpect(jsonPath("$.items[4].email").value("admin@example.com"));
        ask("?page=99999999").andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        ask("?page=-1").andExpect(status().isBadRequest());
        ask("?email=%25").andExpect(jsonPath("$.totalItems").value(0)); // a real percent sign, not "anything"
    }

    @Test
    void countsWhoIsNewThisMonth() throws Exception {
        signUp("anna@example.com");
        jdbc.update("UPDATE identity.account SET created_at = ? WHERE email = 'anna@example.com'", Timestamp.from(clock.instant()));

        ask("/totals").andExpect(jsonPath("$.total").value(2)).andExpect(jsonPath("$.newThisMonth").value(1));
    }

    @Test
    void onlyForSomebodyWhoIsAnAdminNow() throws Exception {
        Cookie anna = signUp("anna@example.com");
        for (String address : new String[]{"", "/totals", "/" + idOf("anna@example.com")}) {
            assertThat(codeOf(address, anna)).as(address).isEqualTo(403);
            assertThat(codeOf(address, new Cookie("access_token", "not.a.token"))).as(address).isEqualTo(401);
            assertThat(mockMvc.perform(MockMvcRequestBuilders.get(ACCOUNTS + address)).andReturn().getResponse().getStatus()).isEqualTo(401);
        }

        jdbc.update("UPDATE identity.account SET role = 'MEMBER'"); // the token still says ADMIN
        assertThat(codeOf("", admin)).isEqualTo(403);
    }

    private ResultActions ask(String address) throws Exception {
        return mockMvc.perform(MockMvcRequestBuilders.get(URI.create(ACCOUNTS + address)).cookie(admin));
    }

    private int codeOf(String address, Cookie token) throws Exception {
        return mockMvc.perform(MockMvcRequestBuilders.get(ACCOUNTS + address).cookie(token)).andReturn().getResponse().getStatus();
    }

    private UUID idOf(String email) {
        return jdbc.queryForObject("SELECT id FROM identity.account WHERE email = ?", UUID.class, email);
    }

    private Cookie signUp(String email) throws Exception {
        String form = "{\"email\": \"" + email + "\", \"password\": \"lindenbaum42\"}";
        var answer = mockMvc.perform(post("/api/auth/signup").header("Origin", "http://localhost:5173")
                .contentType(MediaType.APPLICATION_JSON).content(form)).andReturn().getResponse();
        return new Cookie("access_token", answer.getCookie("access_token").getValue());
    }
}
