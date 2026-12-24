/*
 * GenreController.java
 *
 * Version 2.0
 *
 * Author: Elene Margalitadze
 *
 * Copyright (c) 2026 Elene Margalitadze
 *
 * 24 December 2026
 *
 * REST endpoints for genres.
 */
package ge.melodia.controller.api;

import java.util.List;

import ge.melodia.dto.GenreRequest;
import ge.melodia.dto.GenreResponse;
import ge.melodia.dto.GenreStatsView;
import ge.melodia.service.GenreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Genre API.
 */
@RestController
@RequestMapping("/api/genres")
@Tag(name = "Genres", description = "Music genres")
public class GenreController {

    private final GenreService genreService;

    public GenreController(GenreService genreService) {
        this.genreService = genreService;
    }

    @SecurityRequirements
    @Operation(summary = "List all genres")
    @GetMapping
    public List<GenreResponse> list() {
        return genreService.findAll();
    }

    @SecurityRequirements
    @Operation(summary = "Number of songs per genre (native SQL)")
    @GetMapping("/stats")
    public List<GenreStatsView> stats() {
        return genreService.getStatistics();
    }

    @SecurityRequirements
    @Operation(summary = "Get one genre")
    @GetMapping("/{id}")
    public GenreResponse get(@PathVariable Long id) {
        return genreService.findById(id);
    }

    @Operation(summary = "Rename a genre (ADMIN)")
    @PutMapping("/{id}")
    public GenreResponse update(@PathVariable Long id,
            @Valid @RequestBody GenreRequest request) {
        return genreService.update(id, request);
    }

    @Operation(summary = "Create a genre (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GenreResponse create(@Valid @RequestBody GenreRequest request) {
        return genreService.create(request);
    }

    @Operation(summary = "Delete a genre (ADMIN)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        genreService.delete(id);
    }
}
