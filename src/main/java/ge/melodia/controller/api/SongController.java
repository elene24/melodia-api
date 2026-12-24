/*
 * SongController.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * REST endpoints for songs.
 */
package ge.melodia.controller.api;

import java.util.List;
import java.util.Map;

import ge.melodia.dto.SongRequest;
import ge.melodia.dto.SongResponse;
import ge.melodia.dto.SongStatsResponse;
import ge.melodia.service.SongService;
import ge.melodia.service.SongService.SongAudio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Song API. Reading is public; uploading, changing and deleting songs
 * needs the ADMIN role; counting a play needs a login.
 */
@RestController
@RequestMapping("/api/songs")
@Tag(name = "Songs", description = "Search, upload and stream songs")
public class SongController {

    private final SongService songService;

    public SongController(SongService songService) {
        this.songService = songService;
    }

    @GetMapping
    @SecurityRequirements
    @Operation(summary = "Search songs",
            description = "Matches the title or artist name. Supports "
                    + "page, size and sort, e.g. sort=playCount,desc")
    public Page<SongResponse> list(
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(required = false) String genre,
            @ParameterObject @PageableDefault(size = 10, sort = "title",
                    direction = Sort.Direction.ASC) Pageable pageable) {
        return songService.search(query, genre, pageable);
    }

    @GetMapping("/{id}")
    @SecurityRequirements
    @Operation(summary = "Get one song")
    public SongResponse get(@PathVariable Long id) {
        return songService.findById(id);
    }

    @GetMapping("/trending")
    @SecurityRequirements
    @Operation(summary = "Top 10 most played songs")
    public List<SongResponse> trending() {
        return songService.findTrending();
    }

    @GetMapping("/short")
    @SecurityRequirements
    @Operation(summary = "Songs of a genre up to a maximum length")
    public List<SongResponse> shortSongs(@RequestParam String genre,
            @RequestParam(defaultValue = "180") int maxDuration) {
        return songService.findShortSongs(genre, maxDuration);
    }

    @GetMapping("/most-liked")
    @SecurityRequirements
    @Operation(summary = "Songs ranked by number of likes")
    public List<SongStatsResponse> mostLiked(
            @RequestParam(required = false) String genre,
            @RequestParam(defaultValue = "10") int limit) {
        return songService.findMostLiked(genre, limit);
    }

    /**
     * Uploads a song as multipart/form-data: the text fields are bound
     * to {@link SongRequest} and the audio file is the "audioFile" part.
     *
     * @param request   validated song metadata
     * @param audioFile the audio file
     * @return the created song
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload a song (ADMIN)",
            description = "multipart/form-data with the metadata fields "
                    + "and an audio file (mp3, wav, ogg, m4a, flac)")
    public SongResponse upload(@Valid @ModelAttribute SongRequest request,
            @RequestParam("audioFile") MultipartFile audioFile) {
        return songService.create(request, audioFile);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update song metadata (ADMIN)")
    public SongResponse update(@PathVariable Long id,
            @Valid @RequestBody SongRequest request) {
        return songService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a song and its audio file (ADMIN)")
    public void delete(@PathVariable Long id) {
        songService.delete(id);
    }

    @PostMapping("/{id}/play")
    @Operation(summary = "Count one play (logged-in users)")
    public Map<String, Long> play(@PathVariable Long id) {
        return Map.of("playCount", songService.registerPlay(id));
    }

    /**
     * Streams the audio file. Spring supports HTTP Range requests for
     * {@link Resource} bodies, so players can seek in the track.
     *
     * @param id song id
     * @return the audio file
     */
    @GetMapping("/{id}/stream")
    @SecurityRequirements
    @Operation(summary = "Stream the audio file",
            description = "Returns audio (not JSON); open it in a browser "
                    + "or audio player")
    public ResponseEntity<Resource> stream(@PathVariable Long id) {
        SongAudio audio = songService.loadAudio(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(audio.contentType()))
                .body(audio.resource());
    }
}
