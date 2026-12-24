/*
 * UserService.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * Business logic for accounts, profiles, likes and follows.
 */
package ge.melodia.service;

import java.util.List;

import ge.melodia.dto.ChangePasswordRequest;
import ge.melodia.dto.RegisterRequest;
import ge.melodia.dto.SongResponse;
import ge.melodia.dto.UserRequest;
import ge.melodia.dto.UserResponse;
import ge.melodia.entity.Artist;
import ge.melodia.entity.Role;
import ge.melodia.entity.Song;
import ge.melodia.entity.User;
import ge.melodia.exception.DuplicateResourceException;
import ge.melodia.exception.InvalidPasswordException;
import ge.melodia.exception.ResourceNotFoundException;
import ge.melodia.repository.ArtistRepository;
import ge.melodia.repository.SongRepository;
import ge.melodia.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registers users, manages profiles and handles liked songs and
 * followed artists. Methods that act on "the current user" receive the
 * username of the logged-in user from the controller.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final SongRepository songRepository;
    private final ArtistRepository artistRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
            SongRepository songRepository, ArtistRepository artistRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.songRepository = songRepository;
        this.artistRepository = artistRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Creates a new account with the USER role. The password is stored
     * only as a BCrypt hash.
     *
     * @param request account data
     * @return the created user
     */
    @Transactional
    public UserResponse register(RegisterRequest request) {
        checkUnique(request.getUsername(), request.getEmail(), null);

        User user = new User(request.getUsername().trim(),
                request.getEmail().trim(), request.getDisplayName().trim(),
                passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.USER);
        return UserResponse.from(userRepository.save(user));
    }

    /* ---------- the logged-in user's own data ---------- */

    @Transactional(readOnly = true)
    public UserResponse getProfile(String username) {
        return UserResponse.from(getByUsername(username));
    }

    @Transactional
    public UserResponse updateProfile(String username, UserRequest request) {
        User user = getByUsername(username);
        return UserResponse.from(applyUpdate(user, request));
    }

    /**
     * Changes the password after checking the current one.
     *
     * @param username logged-in user
     * @param request  current and new password
     */
    @Transactional
    public void changePassword(String username,
            ChangePasswordRequest request) {
        User user = getByUsername(username);
        if (!passwordEncoder.matches(request.getCurrentPassword(),
                user.getPasswordHash())) {
            throw new InvalidPasswordException(
                    "Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
    }

    @Transactional(readOnly = true)
    public Page<SongResponse> findLikedSongs(String username,
            Pageable pageable) {
        User user = getByUsername(username);
        return songRepository.findLikedByUser(user.getId(), pageable)
                .map(SongResponse::from);
    }

    @Transactional(readOnly = true)
    public List<SongResponse> findRecommendations(String username,
            int limit) {
        User user = getByUsername(username);
        return songRepository
                .findRecommendedForUser(user.getId(),
                        PageRequest.of(0, limit))
                .stream()
                .map(SongResponse::from)
                .toList();
    }

    /**
     * Likes a song. Liking a song twice has no effect.
     *
     * @param username logged-in user
     * @param songId   song id
     * @return the updated user
     */
    @Transactional
    public UserResponse likeSong(String username, Long songId) {
        User user = getByUsername(username);
        user.getLikedSongs().add(getSong(songId));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse unlikeSong(String username, Long songId) {
        User user = getByUsername(username);
        user.getLikedSongs().remove(getSong(songId));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse followArtist(String username, Long artistId) {
        User user = getByUsername(username);
        user.getFollowedArtists().add(getArtist(artistId));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse unfollowArtist(String username, Long artistId) {
        User user = getByUsername(username);
        user.getFollowedArtists().remove(getArtist(artistId));
        return UserResponse.from(user);
    }

    /* ---------- user management (ADMIN) ---------- */

    @Transactional(readOnly = true)
    public Page<UserResponse> findAll(Pageable pageable) {
        return userRepository.findAll(pageable).map(UserResponse::from);
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        return UserResponse.from(getUser(id));
    }

    @Transactional
    public UserResponse update(Long id, UserRequest request) {
        return UserResponse.from(applyUpdate(getUser(id), request));
    }

    @Transactional
    public UserResponse changeRole(Long id, Role role) {
        User user = getUser(id);
        user.setRole(role);
        return UserResponse.from(user);
    }

    /**
     * Deletes a user. Playlists are removed by cascade; the rows in the
     * like and follow join tables are removed by Hibernate because the
     * user owns those relationships.
     *
     * @param id user id
     */
    @Transactional
    public void delete(Long id) {
        userRepository.delete(getUser(id));
    }

    /* ---------- helpers ---------- */

    private User applyUpdate(User user, UserRequest request) {
        checkUnique(request.getUsername(), request.getEmail(), user.getId());
        user.setUsername(request.getUsername().trim());
        user.setEmail(request.getEmail().trim());
        user.setDisplayName(request.getDisplayName().trim());
        return user;
    }

    /* For a new user, pass null as id. */
    private void checkUnique(String username, String email, Long id) {
        boolean usernameTaken = id == null
                ? userRepository.existsByUsernameIgnoreCase(username)
                : userRepository.existsByUsernameIgnoreCaseAndIdNot(
                        username, id);
        if (usernameTaken) {
            throw new DuplicateResourceException("Username '" + username
                    + "' is already taken");
        }

        boolean emailTaken = id == null
                ? userRepository.existsByEmailIgnoreCase(email)
                : userRepository.existsByEmailIgnoreCaseAndIdNot(email, id);
        if (emailTaken) {
            throw new DuplicateResourceException("Email '" + email
                    + "' is already registered");
        }
    }

    private User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private User getByUsername(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User '" + username + "'"));
    }

    private Song getSong(Long id) {
        return songRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Song", id));
    }

    private Artist getArtist(Long id) {
        return artistRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Artist", id));
    }
}
