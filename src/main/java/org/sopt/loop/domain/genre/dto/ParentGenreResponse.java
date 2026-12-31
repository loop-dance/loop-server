package org.sopt.loop.domain.genre.dto;

import java.util.List;
import org.sopt.loop.domain.genre.entity.Genre;

/** 상위 장르와 그 세부 장르. 세부 장르가 없으면 children은 빈 목록이다. */
public record ParentGenreResponse(Long id, String name, List<GenreResponse> children) {

    public static ParentGenreResponse of(Genre genre, List<Genre> children) {
        return new ParentGenreResponse(
                genre.getId(), genre.getName(), children.stream().map(GenreResponse::from).toList());
    }
}
