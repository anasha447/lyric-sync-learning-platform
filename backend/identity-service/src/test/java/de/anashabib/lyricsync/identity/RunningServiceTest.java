package de.anashabib.lyricsync.identity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What Docker and the server rely on, and what the running service may do in the database. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RunningServiceTest {

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health/readiness", "/actuator/prometheus", "/v3/api-docs"})
    void operationalPagesAnswer(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk());
    }

    @Test
    void theApiDocsListTheEndpointsWithoutTheCookies() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/auth/login'].post").exists())
                .andExpect(jsonPath("$.paths['/api/auth/signup'].post").exists());
    }

    @Test
    void sensitivePagesStayHidden() throws Exception {
        mockMvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
    }

    @Test
    void theServiceHasItsOwnDatabaseUserWithoutSpecialRights() {
        assertThat(jdbc.queryForObject("SELECT current_user", String.class)).isEqualTo("lyricsync_identity");
        assertThat(jdbc.queryForObject("""
                SELECT rolsuper OR rolcreatedb OR rolcreaterole OR rolreplication OR rolbypassrls
                FROM pg_roles WHERE rolname = current_user""", Boolean.class)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"DROP TABLE identity.account", "ALTER TABLE identity.account ADD COLUMN x TEXT",
            "CREATE TABLE identity.extra (id INT)", "CREATE TABLE public.extra (id INT)", "CREATE ROLE intruder"})
    void theServiceMayNotChangeTheDatabaseItself(String statement) {
        assertThatThrownBy(() -> jdbc.execute(statement)).rootCause()
                .isInstanceOfSatisfying(SQLException.class, e -> assertThat(e.getSQLState()).isEqualTo("42501"));
    }
}
