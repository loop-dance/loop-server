package org.sopt.loop.domain.genre.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.genre.dto.GenreListResponse;
import org.sopt.loop.domain.genre.service.GenreService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Genre", description = "장르")
@RestController
@RequiredArgsConstructor
public class GenreController {
    private final GenreService genreService;

    @Operation(summary = "장르 목록", description = "시작하지 않은 수업이 있는 장르만 준다. 마감과 휴강은 있는 것으로 본다.")
    @GetMapping("/genres")
    public GenreListResponse getGenres() {
        return genreService.getGenres();
    }
}
