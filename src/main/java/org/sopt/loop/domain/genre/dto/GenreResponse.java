package org.sopt.loop.domain.genre.dto;

import org.sopt.loop.domain.genre.entity.Genre;

public record GenreResponse(Long id, String name) {
    public static GenreResponse from(Genre genre) {
        return new GenreResponse(genre.getId(), genre.getName());
    }
}
