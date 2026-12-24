/*
 * MelodiaApiIntegrationTest.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * End-to-end tests of the secured REST API (in-memory H2 database).
 */
package ge.melodia;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request
        .SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request
        .MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result
        .MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ge.melodia.entity.Role;
import ge.melodia.entity.User;
import ge.melodia.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet
        .AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Exercises authentication, authorization, CRUD, uploads, pagination
 * and the JSON error format. (Field injection is only used here because
 * JUnit creates test classes itself; application code uses constructor
 * injection.)
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class MelodiaApiIntegrationTest {

    private static final RequestPostProcessor ADMIN =
            httpBasic("boss", "admin-pass");
    private static final RequestPostProcessor LISTENER =
            httpBasic("ana", "listener-pass");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void createUsers() {
        User admin = new User("boss", "boss@example.com", "Boss",
                passwordEncoder.encode("admin-pass"));
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
        userRepository.save(new User("ana", "ana@example.com", "Ana",
                passwordEncoder.encode("listener-pass")));
    }

    @Test
    void publicReadsAndSwaggerNeedNoLogin() throws Exception {
        mockMvc.perform(get("/api/songs")).andExpect(status().isOk());
        mockMvc.perform(get("/api/genres")).andExpect(status().isOk());
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.basicAuth")
                        .exists());
    }

    @Test
    void protectedEndpointsReturnJsonErrors() throws Exception {
        mockMvc.perform(get("/api/profile"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status", is(401)));

        mockMvc.perform(get("/api/profile")
                        .with(httpBasic("ana", "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message",
                        is("Invalid username or password")));

        mockMvc.perform(post("/api/genres").with(LISTENER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Jazz\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)));

        mockMvc.perform(get("/api/users").with(LISTENER))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/songs/12345"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message",
                        is("Song with id 12345 was not found")));
    }

    @Test
    void registerThenLogIn() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"x\",\"email\":\"bad\","
                                + "\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"newbie\",\"email\":"
                                + "\"newbie@example.com\",\"displayName\":"
                                + "\"New\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role", is("USER")))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(get("/api/profile")
                        .with(httpBasic("newbie", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is("newbie")));

        String hash = userRepository.findByUsernameIgnoreCase("newbie")
                .orElseThrow().getPasswordHash();
        org.junit.jupiter.api.Assertions.assertTrue(hash.startsWith("$2"),
                "password must be stored as a BCrypt hash");
    }

    @Test
    void fullFlowWithRolesAndOwnership() throws Exception {
        long genreId = postJson("/api/genres", "{\"name\":\"Synthwave\"}",
                ADMIN);
        mockMvc.perform(put("/api/genres/" + genreId).with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Synthwave\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/genres/" + genreId).with(LISTENER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Other\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/genres/" + genreId))
                .andExpect(jsonPath("$.name", is("Synthwave")));

        long artistId = postJson("/api/artists",
                "{\"name\":\"Test Artist\",\"bio\":\"bio\"}", ADMIN);
        long albumId = postJson("/api/albums", "{\"title\":\"First\","
                + "\"releaseDate\":\"2024-01-01\",\"artistId\":"
                + artistId + "}", ADMIN);

        MockMultipartFile audio = new MockMultipartFile("audioFile",
                "track.mp3", "audio/mpeg", new byte[] {1, 2, 3, 4});
        MvcResult upload = mockMvc.perform(multipart("/api/songs")
                        .file(audio).with(ADMIN)
                        .param("title", "Night Drive")
                        .param("durationSeconds", "200")
                        .param("albumId", String.valueOf(albumId))
                        .param("genreIds", String.valueOf(genreId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.genres[0]", is("Synthwave")))
                .andReturn();
        long songId = idOf(upload);

        mockMvc.perform(put("/api/artists/" + artistId).with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Renamed\",\"bio\":\"b\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Renamed")));

        mockMvc.perform(get("/api/songs").param("q", "night")
                        .param("sort", "playCount,desc").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page.totalElements", is(1)));

        mockMvc.perform(post("/api/songs/" + songId + "/play")
                        .with(LISTENER))
                .andExpect(jsonPath("$.playCount", is(1)));

        long playlistId = postJson("/api/profile/playlists",
                "{\"name\":\"Mix\"}", LISTENER);
        mockMvc.perform(post("/api/playlists/" + playlistId + "/songs/"
                        + songId).with(LISTENER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDurationSeconds", is(200)));
        mockMvc.perform(post("/api/playlists/" + playlistId + "/songs/"
                        + songId).with(LISTENER))
                .andExpect(status().isConflict());

        // another user may not change ana's playlist
        postJsonStatus("/api/auth/register", "{\"username\":\"other\","
                + "\"email\":\"o@example.com\",\"displayName\":\"O\","
                + "\"password\":\"other-pass\"}", null, 201);
        mockMvc.perform(delete("/api/playlists/" + playlistId)
                        .with(httpBasic("other", "other-pass")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message",
                        is("You can only change your own playlists")));

        mockMvc.perform(post("/api/profile/liked-songs/" + songId)
                        .with(LISTENER))
                .andExpect(jsonPath("$.likedSongCount", is(1)));
        mockMvc.perform(get("/api/songs/most-liked"))
                .andExpect(jsonPath("$[0].likes", is(1)));

        mockMvc.perform(get("/api/songs/" + songId + "/stream"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/songs/" + songId).with(ADMIN))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/songs/" + songId))
                .andExpect(status().isNotFound());
    }

    @Test
    void passwordChange() throws Exception {
        mockMvc.perform(put("/api/profile/password").with(LISTENER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"nope\","
                                + "\"newPassword\":\"brand-new-pass\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/profile/password").with(LISTENER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"listener-pass\","
                                + "\"newPassword\":\"brand-new-pass\"}"))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/profile")
                        .with(httpBasic("ana", "brand-new-pass")))
                .andExpect(status().isOk());
    }

    private long postJson(String url, String json,
            RequestPostProcessor user) throws Exception {
        return idOf(postJsonStatus(url, json, user, 201));
    }

    private MvcResult postJsonStatus(String url, String json,
            RequestPostProcessor user, int expected) throws Exception {
        var request = post(url).contentType(MediaType.APPLICATION_JSON)
                .content(json);
        if (user != null) {
            request = request.with(user);
        }
        return mockMvc.perform(request)
                .andExpect(status().is(expected))
                .andReturn();
    }

    private long idOf(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(
                result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }
}
