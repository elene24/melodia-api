/*
 * ProfileController.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * REST endpoints for the logged-in user's own data.
 */
package ge.melodia.controller.api;

import java.security.Principal;
import java.util.List;

import ge.melodia.dto.ChangePasswordRequest;
import ge.melodia.dto.PlaylistRequest;
import ge.melodia.dto.PlaylistResponse;
import ge.melodia.dto.PlaylistSummaryResponse;
import ge.melodia.dto.SongResponse;
import ge.melodia.dto.UserRequest;
import ge.melodia.dto.UserResponse;
import ge.melodia.service.PlaylistService;
import ge.melodia.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
 * Everything under /api/profile needs a login and works on the user who
 * sent the request, so a user can never act on someone else's account.
 */
@RestController
@RequestMapping("/api/profile")
@Tag(name = "Profile", description = "The logged-in user's account, "
        + "likes, follows and playlists")
public class ProfileController {

    private final UserService userService;
    private final PlaylistService playlistService;

    public ProfileController(UserService userService,
            PlaylistService playlistService) {
        this.userService = userService;
        this.playlistService = playlistService;
    }

    @GetMapping
    @Operation(summary = "Show my profile")
    public UserResponse get(Principal principal) {
        return userService.getProfile(principal.getName());
    }

    @PutMapping
    @Operation(summary = "Update my profile",
            description = "After changing the username, log in with the "
                    + "new one")
    public UserResponse update(@Valid @RequestBody UserRequest request,
            Principal principal) {
        return userService.updateProfile(principal.getName(), request);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Change my password")
    public void changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Principal principal) {
        userService.changePassword(principal.getName(), request);
    }

    @GetMapping("/liked-songs")
    @Operation(summary = "My liked songs (paginated)")
    public Page<SongResponse> likedSongs(Principal principal,
            @ParameterObject @PageableDefault(size = 10, sort = "title")
            Pageable pageable) {
        return userService.findLikedSongs(principal.getName(), pageable);
    }

    @PostMapping("/liked-songs/{songId}")
    @Operation(summary = "Like a song")
    public UserResponse like(@PathVariable Long songId, Principal principal) {
        return userService.likeSong(principal.getName(), songId);
    }

    @DeleteMapping("/liked-songs/{songId}")
    @Operation(summary = "Unlike a song")
    public UserResponse unlike(@PathVariable Long songId,
            Principal principal) {
        return userService.unlikeSong(principal.getName(), songId);
    }

    @PostMapping("/followed-artists/{artistId}")
    @Operation(summary = "Follow an artist")
    public UserResponse follow(@PathVariable Long artistId,
            Principal principal) {
        return userService.followArtist(principal.getName(), artistId);
    }

    @DeleteMapping("/followed-artists/{artistId}")
    @Operation(summary = "Unfollow an artist")
    public UserResponse unfollow(@PathVariable Long artistId,
            Principal principal) {
        return userService.unfollowArtist(principal.getName(), artistId);
    }

    @GetMapping("/recommendations")
    @Operation(summary = "Songs by followed artists I haven't liked yet")
    public List<SongResponse> recommendations(Principal principal,
            @RequestParam(defaultValue = "10") int limit) {
        return userService.findRecommendations(principal.getName(), limit);
    }

    @GetMapping("/playlists")
    @Operation(summary = "My playlists")
    public List<PlaylistSummaryResponse> playlists(Principal principal) {
        return playlistService.findByOwner(principal.getName());
    }

    @PostMapping("/playlists")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a playlist")
    public PlaylistResponse createPlaylist(
            @Valid @RequestBody PlaylistRequest request,
            Principal principal) {
        return playlistService.create(principal.getName(), request);
    }
}
