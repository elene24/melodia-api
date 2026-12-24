/*
 * PlaylistController.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * REST endpoints for playlists.
 */
package ge.melodia.controller.api;

import java.security.Principal;

import ge.melodia.dto.PlaylistRequest;
import ge.melodia.dto.PlaylistResponse;
import ge.melodia.dto.PlaylistSummaryResponse;
import ge.melodia.service.PlaylistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Playlist API. Anyone can read playlists; only the owner (or an ADMIN)
 * can change one. New playlists are created with
 * {@code POST /api/profile/playlists}.
 *
 * <p>{@link Principal} is the logged-in user, filled in by Spring
 * Security from the HTTP Basic credentials.
 */
@RestController
@RequestMapping("/api/playlists")
@Tag(name = "Playlists", description = "Browse and edit playlists")
public class PlaylistController {

    private final PlaylistService playlistService;

    public PlaylistController(PlaylistService playlistService) {
        this.playlistService = playlistService;
    }

    @GetMapping
    @SecurityRequirements
    @Operation(summary = "Search playlists (paginated)")
    public Page<PlaylistSummaryResponse> list(
            @RequestParam(required = false) String name,
            @ParameterObject @PageableDefault(size = 10, sort = "updatedAt",
                    direction = Sort.Direction.DESC) Pageable pageable) {
        return playlistService.search(name, pageable);
    }

    @GetMapping("/{id}")
    @SecurityRequirements
    @Operation(summary = "Get a playlist with its songs")
    public PlaylistResponse get(@PathVariable Long id) {
        return playlistService.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Rename a playlist (owner or ADMIN)")
    public PlaylistResponse update(@PathVariable Long id,
            @Valid @RequestBody PlaylistRequest request, Principal principal) {
        return playlistService.update(id, request, principal.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a playlist (owner or ADMIN)")
    public void delete(@PathVariable Long id, Principal principal) {
        playlistService.delete(id, principal.getName());
    }

    @PostMapping("/{id}/songs/{songId}")
    @Operation(summary = "Add a song to a playlist (owner or ADMIN)")
    public PlaylistResponse addSong(@PathVariable Long id,
            @PathVariable Long songId, Principal principal) {
        return playlistService.addSong(id, songId, principal.getName());
    }

    @DeleteMapping("/{id}/songs/{songId}")
    @Operation(summary = "Remove a song from a playlist (owner or ADMIN)")
    public PlaylistResponse removeSong(@PathVariable Long id,
            @PathVariable Long songId, Principal principal) {
        return playlistService.removeSong(id, songId, principal.getName());
    }
}
