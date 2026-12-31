package org.sopt.loop.domain.genre.service;

import static java.util.stream.Collectors.groupingBy;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.genre.dto.GenreListResponse;
import org.sopt.loop.domain.genre.dto.ParentGenreResponse;
import org.sopt.loop.domain.genre.entity.Genre;
import org.sopt.loop.domain.genre.repository.GenreQueryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class GenreService {
    private final GenreQueryRepository genreQueryRepository;
    private final Clock clock;

    public GenreListResponse getGenres() {
        List<Genre> genres = genreQueryRepository.findAllWithUpcomingLesson(LocalDateTime.now(clock));
        Map<Long, List<Genre>> childrenByParentId =
                genres.stream()
                        .filter(genre -> genre.getParent() != null)
                        .collect(groupingBy(genre -> genre.getParent().getId()));
        return new GenreListResponse(
                genres.stream()
                        .filter(genre -> genre.getParent() == null)
                        .map(genre ->
                                ParentGenreResponse.of(
                                        genre, childrenByParentId.getOrDefault(genre.getId(), List.of())))
                        .toList());
    }
}
