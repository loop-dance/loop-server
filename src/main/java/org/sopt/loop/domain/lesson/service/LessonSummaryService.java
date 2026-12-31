package org.sopt.loop.domain.lesson.service;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.dancer.entity.Dancer;
import org.sopt.loop.domain.genre.entity.Genre;
import org.sopt.loop.domain.lesson.dto.LessonSummaryResponse;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.lesson.entity.LessonDancer;
import org.sopt.loop.domain.lesson.entity.LessonGenre;
import org.sopt.loop.domain.lesson.repository.LessonDancerRepository;
import org.sopt.loop.domain.lesson.repository.LessonGenreRepository;
import org.sopt.loop.domain.wish.repository.WishRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 목록에 보이는 수업 한 줄을 만든다. 수업 목록과 찜 목록이 함께 써서 같은 수업이 어디서나 똑같이 보인다. */
@Service
@Transactional
@RequiredArgsConstructor
public class LessonSummaryService {
    private final LessonGenreRepository lessonGenreRepository;
    private final LessonDancerRepository lessonDancerRepository;
    private final WishRepository wishRepository;

    /** 받은 순서를 지킨다. */
    public List<LessonSummaryResponse> getSummaries(@Nullable Long memberId, List<Lesson> lessons, LocalDateTime now) {
        List<Long> lessonIds = lessons.stream().map(Lesson::getId).toList();
        Map<Long, List<Genre>> genresByLessonId = findGenresByLessonId(lessonIds);
        Map<Long, List<Dancer>> dancersByLessonId = findDancersByLessonId(lessonIds);
        Set<Long> wishedIds = wishRepository.findAllLessonIds(memberId, lessonIds);
        return lessons.stream()
                .map(lesson ->
                        LessonSummaryResponse.of(
                                lesson,
                                genresByLessonId.getOrDefault(lesson.getId(), List.of()),
                                dancersByLessonId.getOrDefault(lesson.getId(), List.of()),
                                wishedIds.contains(lesson.getId()),
                                now))
                .toList();
    }

    private Map<Long, List<Genre>> findGenresByLessonId(List<Long> lessonIds) {
        return lessonGenreRepository.findAllByLessonIdInOrderByGenreId(lessonIds).stream()
                .collect(groupingBy(link -> link.getLesson().getId(), mapping(LessonGenre::getGenre, toList())));
    }

    private Map<Long, List<Dancer>> findDancersByLessonId(List<Long> lessonIds) {
        return lessonDancerRepository.findAllByLessonIdInOrderByDancerId(lessonIds).stream()
                .collect(groupingBy(link -> link.getLesson().getId(), mapping(LessonDancer::getDancer, toList())));
    }
}
