package com.poketeambuilder.controllers;

import java.util.List;

import com.poketeambuilder.dtos.front.format.GameFormatReadDto;
import com.poketeambuilder.dtos.front.format.GameFormatWriteDto;

import com.poketeambuilder.services.query.GameFormatQueryService;
import com.poketeambuilder.services.command.GameFormatCommandService;

import com.poketeambuilder.infrastructure.security.AuthenticatedUser;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/** Formats: public reads, admin-only writes. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class GameFormatController {

    private final GameFormatQueryService gameFormatQueryService;
    private final GameFormatCommandService gameFormatCommandService;

    /** Current and upcoming formats; outdated ones too with {@code includeOutdated=true}. */
    @GetMapping("/formats")
    public ResponseEntity<List<GameFormatReadDto>> getFormats(@RequestParam(defaultValue = "false") boolean includeOutdated) {
        return ResponseEntity.ok(gameFormatQueryService.findAll(includeOutdated));
    }

    @GetMapping("/formats/{id}")
    public ResponseEntity<GameFormatReadDto> getFormat(@PathVariable Integer id) {
        return ResponseEntity.ok(gameFormatQueryService.findById(id));
    }

    @PostMapping("/admin/formats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<GameFormatReadDto> createFormat(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody GameFormatWriteDto dto) {
        Integer id = gameFormatCommandService.create(user.getId(), user.getUsername(), dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(gameFormatQueryService.findById(id));
    }

    @PutMapping("/admin/formats/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<GameFormatReadDto> updateFormat(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Integer id, @Valid @RequestBody GameFormatWriteDto dto) {
        gameFormatCommandService.update(user.getId(), user.getUsername(), id, dto);
        return ResponseEntity.ok(gameFormatQueryService.findById(id));
    }

    @PostMapping("/admin/formats/{id}/copy")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<GameFormatReadDto> copyFormat(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Integer id) {
        Integer copyId = gameFormatCommandService.copy(user.getId(), user.getUsername(), id);
        return ResponseEntity.status(HttpStatus.CREATED).body(gameFormatQueryService.findById(copyId));
    }
}
