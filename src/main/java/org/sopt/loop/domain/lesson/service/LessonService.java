package org.sopt.loop.domain.lesson.service;

import static java.util.stream.Collectors.toSet;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.dancer.entity.Dancer;
import org.sopt.loop.domain.genre.entity.Genre;
import org.sopt.loop.domain.genre.repository.GenreRepository;
import org.sopt.loop.domain.lesson.dto.LessonCheckedAtResponse;
import org.sopt.loop.domain.lesson.dto.LessonDetailResponse;
import org.sopt.loop.domain.lesson.dto.LessonListResponse;
import org.sopt.loop.domain.lesson.dto.SearchLessonRequest;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.lesson.entity.LessonDancer;
import org.sopt.loop.domain.lesson.entity.LessonGenre;
import org.sopt.loop.domain.lesson.error.LessonErrorCode;
import org.sopt.loop.domain.lesson.repository.LessonDancerRepository;
import org.sopt.loop.domain.lesson.repository.LessonGenreRepository;
import org.sopt.loop.domain.lesson.repository.LessonQueryRepository;
import org.sopt.loop.domain.lesson.repository.LessonRepository;
import org.sopt.loop.domain.wish.repository.WishRepository;
import org.sopt.loop.global.dto.PageParams;
import org.sopt.loop.global.error.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 이용자에게 수업을 보여준다. 수업을 고치는 일은 AdminLessonService가 한다. */
@Service
@Transactional
@RequiredArgsConstructor
public class LessonService {
    private final LessonRepository lessonRepository;
    private final LessonQueryRepository lessonQueryRepository;
    private final LessonGenreRepository lessonGenreRepository;
    private final LessonDancerRepository lessonDancerRepository;
    private final GenreRepository genreRepository;
    private final WishRepository wishRepository;
    private final LessonSummaryService lessonSummaryService;
    private final Clock clock;

    public LessonListResponse getLessons(@Nullable Long memberId, SearchLessonRequest request, PageParams pageParams) {
        if (request.minPrice() != null && request.maxPrice() != null && request.minPrice() > request.maxPrice()) {
            throw new BusinessException(LessonErrorCode.LESSON_PRICE_RANGE_INVALID);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        List<Long> genreIds = excludeParentGenres(request.genreIds());
        List<Lesson> lessons = lessonQueryRepository.findAllByRequest(request, genreIds, now, pageParams.toPageable());
        return LessonListResponse.of(
                lessonSummaryService.getSummaries(memberId, lessons, now),
                pageParams,
                lessonQueryRepository.countByRequest(request, genreIds, now));
    }

    public LessonDetailResponse getLesson(@Nullable Long memberId, Long lessonId) {
        Lesson lesson =
                lessonRepository
                        .findDetailByIdAndDeletedAtIsNull(lessonId)
                        .orElseThrow(() -> new BusinessException(LessonErrorCode.LESSON_NOT_FOUND));
        return LessonDetailResponse.of(
                lesson,
                findGenres(lessonId),
                findDancers(lessonId),
                memberId != null && wishRepository.existsByMemberIdAndLessonId(memberId, lessonId),
                LocalDateTime.now(clock));
    }

    public LessonCheckedAtResponse getCheckedAt() {
        return new LessonCheckedAtResponse(lessonRepository.findLatestCheckedAt().orElse(null));
    }

    private List<Genre> findGenres(Long lessonId) {
        return lessonGenreRepository.findAllByLessonIdInOrderByGenreId(List.of(lessonId)).stream()
                .map(LessonGenre::getGenre)
                .toList();
    }

    private List<Dancer> findDancers(Long lessonId) {
        return lessonDancerRepository.findAllByLessonIdInOrderByDancerId(List.of(lessonId)).stream()
                .map(LessonDancer::getDancer)
                .toList();
    }

    /** 세부 장르를 고르면 그 상위 장르는 화면에 선택된 것으로만 보이고 조건에서는 빠진다. */
    private List<Long> excludeParentGenres(List<Long> genreIds) {
        Set<Long> parentIds =
                genreRepository.findAllById(genreIds).stream()
                        .map(Genre::getParent)
                        .filter(Objects::nonNull)
                        .map(Genre::getId)
                        .collect(toSet());
        return genreIds.stream().filter(genreId -> !parentIds.contains(genreId)).toList();
    }
}
