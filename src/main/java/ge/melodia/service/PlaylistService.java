/*
 * PlaylistService.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * Business logic for playlists, including ownership checks.
 */
package ge.melodia.service;

import java.time.LocalDateTime;
import java.util.List;

import ge.melodia.dto.PlaylistRequest;
import ge.melodia.dto.PlaylistResponse;
import ge.melodia.dto.PlaylistSummaryResponse;
import ge.melodia.entity.Playlist;
import ge.melodia.entity.Role;
import ge.melodia.entity.Song;
import ge.melodia.entity.User;
import ge.melodia.exception.DuplicateResourceException;
import ge.melodia.exception.ResourceNotFoundException;
import ge.melodia.repository.PlaylistRepository;
import ge.melodia.repository.SongRepository;
import ge.melodia.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates playlists and adds or removes their songs. Only the owner of
 * a playlist, or an ADMIN, may change it.
 */
@Service
public class PlaylistService {

    private final PlaylistRepository playlistRepository;
    private final UserRepository userRepository;
    private final SongRepository songRepository;

    public PlaylistService(PlaylistRepository playlistRepository,
            UserRepository userRepository, SongRepository songRepository) {
        this.playlistRepository = playlistRepository;
        this.userRepository = userRepository;
        this.songRepository = songRepository;
    }

    @Transactional(readOnly = true)
    public Page<PlaylistSummaryResponse> search(String name,
            Pageable pageable) {
        String text = name == null ? "" : name.trim();
        return playlistRepository.findByNameContainingIgnoreCase(text,
                pageable).map(PlaylistSummaryResponse::from);
    }

    @Transactional(readOnly = true)
    public List<PlaylistSummaryResponse> findByOwner(String username) {
        User owner = getUser(username);
        return playlistRepository
                .findByOwnerIdOrderByCreatedAtDesc(owner.getId())
                .stream()
                .map(PlaylistSummaryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PlaylistResponse findById(Long id) {
        return toResponse(getPlaylist(id));
    }

    @Transactional
    public PlaylistResponse create(String username, PlaylistRequest request) {
        User owner = getUser(username);
        String name = request.getName().trim();
        if (playlistRepository.existsByOwnerIdAndNameIgnoreCase(
                owner.getId(), name)) {
            throw new DuplicateResourceException(
                    "You already have a playlist called '" + name + "'");
        }

        Playlist playlist = new Playlist(name, request.getDescription(),
                owner);
        owner.getPlaylists().add(playlist);
        return toResponse(playlistRepository.save(playlist));
    }

    @Transactional
    public PlaylistResponse update(Long id, PlaylistRequest request,
            String username) {
        Playlist playlist = getPlaylist(id);
        checkCanModify(playlist, username);

        String name = request.getName().trim();
        if (!playlist.getName().equalsIgnoreCase(name)
                && playlistRepository.existsByOwnerIdAndNameIgnoreCase(
                        playlist.getOwner().getId(), name)) {
            throw new DuplicateResourceException(
                    "You already have a playlist called '" + name + "'");
        }

        playlist.setName(name);
        playlist.setDescription(request.getDescription());
        return toResponse(playlistRepository.saveAndFlush(playlist));
    }

    @Transactional
    public void delete(Long id, String username) {
        Playlist playlist = getPlaylist(id);
        checkCanModify(playlist, username);
        playlist.getOwner().getPlaylists().remove(playlist);
        playlistRepository.delete(playlist);
    }

    /**
     * Adds a song to a playlist. Loading both records, checking the
     * owner and duplicates and writing the join-table row happen in one
     * transaction: either everything succeeds or nothing is changed.
     *
     * @param playlistId playlist id
     * @param songId     song id
     * @param username   logged-in user
     * @return the updated playlist
     */
    @Transactional
    public PlaylistResponse addSong(Long playlistId, Long songId,
            String username) {
        Playlist playlist = getPlaylist(playlistId);
        checkCanModify(playlist, username);
        Song song = songRepository.findById(songId)
                .orElseThrow(() -> new ResourceNotFoundException("Song",
                        songId));

        if (!playlist.getSongs().add(song)) {
            throw new DuplicateResourceException("'" + song.getTitle()
                    + "' is already in this playlist");
        }
        playlist.setUpdatedAt(LocalDateTime.now());
        return toResponse(playlistRepository.saveAndFlush(playlist));
    }

    @Transactional
    public PlaylistResponse removeSong(Long playlistId, Long songId,
            String username) {
        Playlist playlist = getPlaylist(playlistId);
        checkCanModify(playlist, username);
        boolean removed = playlist.getSongs()
                .removeIf(song -> song.getId().equals(songId));

        if (!removed) {
            throw new ResourceNotFoundException("Song in playlist", songId);
        }
        playlist.setUpdatedAt(LocalDateTime.now());
        return toResponse(playlistRepository.saveAndFlush(playlist));
    }

    /*
     * Ownership cannot be expressed in SecurityConfig's URL rules, so it
     * is checked here. AccessDeniedException becomes HTTP 403.
     */
    private void checkCanModify(Playlist playlist, String username) {
        User user = getUser(username);
        boolean owner = playlist.getOwner().getId().equals(user.getId());
        if (!owner && user.getRole() != Role.ADMIN) {
            throw new AccessDeniedException(
                    "You can only change your own playlists");
        }
    }

    private PlaylistResponse toResponse(Playlist playlist) {
        Long total = playlistRepository.sumDurationSeconds(playlist.getId());
        return PlaylistResponse.from(playlist, total == null ? 0L : total);
    }

    private Playlist getPlaylist(Long id) {
        return playlistRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Playlist",
                        id));
    }

    private User getUser(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User '" + username + "'"));
    }
}
