package org.sopt.loop.domain.lesson.service;

import static java.util.stream.Collectors.joining;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.coupon.entity.Coupon;
import org.sopt.loop.domain.coupon.error.CouponErrorCode;
import org.sopt.loop.domain.coupon.repository.CouponRepository;
import org.sopt.loop.domain.dancer.entity.Dancer;
import org.sopt.loop.domain.dancer.error.DancerErrorCode;
import org.sopt.loop.domain.dancer.repository.DancerRepository;
import org.sopt.loop.domain.genre.entity.Genre;
import org.sopt.loop.domain.genre.error.GenreErrorCode;
import org.sopt.loop.domain.genre.repository.GenreRepository;
import org.sopt.loop.domain.lesson.dto.AdminLessonDetailResponse;
import org.sopt.loop.domain.lesson.dto.CreateLessonRequest;
import org.sopt.loop.domain.lesson.dto.CreateLessonResponse;
import org.sopt.loop.domain.lesson.dto.UpdateLessonRequest;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.lesson.entity.LessonChange;
import org.sopt.loop.domain.lesson.entity.LessonDancer;
import org.sopt.loop.domain.lesson.entity.LessonGenre;
import org.sopt.loop.domain.lesson.error.LessonErrorCode;
import org.sopt.loop.domain.lesson.repository.LessonChangeRepository;
import org.sopt.loop.domain.lesson.repository.LessonDancerRepository;
import org.sopt.loop.domain.lesson.repository.LessonGenreRepository;
import org.sopt.loop.domain.lesson.repository.LessonRepository;
import org.sopt.loop.domain.song.entity.Song;
import org.sopt.loop.domain.song.error.SongErrorCode;
import org.sopt.loop.domain.song.repository.SongRepository;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.domain.studio.error.StudioErrorCode;
import org.sopt.loop.domain.studio.repository.StudioRepository;
import org.sopt.loop.global.error.BusinessException;
import org.sopt.loop.global.error.CommonErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 운영자가 수업을 등록하고 고치고 지운다. 이용자에게 보여주는 일은 LessonService가 한다. */
@Service
@Transactional
@RequiredArgsConstructor
public class AdminLessonService {
    private final LessonRepository lessonRepository;
    private final LessonGenreRepository lessonGenreRepository;
    private final LessonDancerRepository lessonDancerRepository;
    private final LessonChangeRepository lessonChangeRepository;
    private final StudioRepository studioRepository;
    private final SongRepository songRepository;
    private final CouponRepository couponRepository;
    private final GenreRepository genreRepository;
    private final DancerRepository dancerRepository;
    private final Clock clock;

    public AdminLessonDetailResponse getAdminLesson(Long lessonId) {
        Lesson lesson = findLesson(lessonId);
        List<Long> genreIds =
                lessonGenreRepository.findAllByLessonIdInOrderByGenreId(List.of(lessonId)).stream()
                        .map(link -> link.getGenre().getId())
                        .toList();
        List<Long> dancerIds = findCurrentDancers(lessonId).stream().map(Dancer::getId).toList();
        return AdminLessonDetailResponse.of(lesson, genreIds, dancerIds);
    }

    public CreateLessonResponse createLesson(CreateLessonRequest request) {
        Studio studio =
                studioRepository
                        .findById(request.studioId())
                        .orElseThrow(() -> new BusinessException(StudioErrorCode.STUDIO_NOT_FOUND));
        Song song = findSong(request.songId());
        Coupon coupon = findCoupon(request.couponId());
        List<Genre> genres = findGenres(request.genreIds());
        List<Dancer> dancers = findDancers(request.dancerIds());
        Lesson lesson =
                lessonRepository.save(
                        Lesson.create(
                                studio,
                                song,
                                coupon,
                                request.startsAt(),
                                request.endsAt(),
                                request.difficulty(),
                                request.price(),
                                request.refundPolicy(),
                                request.imageUrl(),
                                request.applyUrl(),
                                request.onsiteGuide(),
                                LocalDateTime.now(clock)));
        saveGenresAndDancers(lesson, genres, dancers);
        return new CreateLessonResponse(lesson.getId());
    }

    public void updateLesson(Long lessonId, UpdateLessonRequest request) {
        Lesson lesson = findLesson(lessonId);
        // @Version은 저장하는 순간에 겹친 것만 막는다. 오래 열어 둔 화면은 여기에서 막는다
        if (lesson.getVersion() != request.version()) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        Song song = findSong(request.songId());
        Coupon coupon = findCoupon(request.couponId());
        List<Genre> genres = findGenres(request.genreIds());
        List<Dancer> dancers = findDancers(request.dancerIds());
        String currentDancerNames = joinNames(findCurrentDancers(lessonId));
        String newDancerNames = joinNames(dancers);
        LessonChange change =
                LessonChange.create(
                        lesson,
                        song,
                        request.canceled(),
                        request.startsAt(),
                        request.endsAt(),
                        currentDancerNames,
                        newDancerNames);

        lesson.reschedule(request.startsAt(), request.endsAt());
        lesson.substitute(currentDancerNames, newDancerNames);
        lesson.changeStatus(request.closed(), request.canceled());
        lesson.changeApplyMethod(request.applyUrl(), request.onsiteGuide());
        lesson.changeDetails(
                song, coupon, request.difficulty(), request.price(), request.refundPolicy(), request.imageUrl());
        lesson.markChecked(LocalDateTime.now(clock));

        lessonGenreRepository.deleteByLessonId(lessonId);
        lessonDancerRepository.deleteByLessonId(lessonId);
        saveGenresAndDancers(lesson, genres, dancers);
        if (!change.isEmpty()) {
            lessonChangeRepository.save(change);
        }
    }

    public void deleteLesson(Long lessonId) {
        findLesson(lessonId).delete(LocalDateTime.now(clock));
    }

    private Lesson findLesson(Long lessonId) {
        return lessonRepository
                .findByIdAndDeletedAtIsNull(lessonId)
                .orElseThrow(() -> new BusinessException(LessonErrorCode.LESSON_NOT_FOUND));
    }

    private @Nullable Song findSong(@Nullable Long songId) {
        if (songId == null) {
            return null;
        }
        return songRepository.findById(songId).orElseThrow(() -> new BusinessException(SongErrorCode.SONG_NOT_FOUND));
    }

    private @Nullable Coupon findCoupon(@Nullable Long couponId) {
        if (couponId == null) {
            return null;
        }
        return couponRepository
                .findById(couponId)
                .orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));
    }

    private List<Genre> findGenres(List<Long> genreIds) {
        Set<Long> distinctIds = Set.copyOf(genreIds);
        List<Genre> genres = genreRepository.findAllById(distinctIds);
        if (genres.size() != distinctIds.size()) {
            throw new BusinessException(GenreErrorCode.GENRE_NOT_FOUND);
        }
        return genres;
    }

    /** 이름을 이을 때 순서가 늘 같도록 번호순으로 돌려준다. */
    private List<Dancer> findDancers(List<Long> dancerIds) {
        Set<Long> distinctIds = Set.copyOf(dancerIds);
        List<Dancer> dancers = dancerRepository.findAllByIdInOrderById(distinctIds);
        if (dancers.size() != distinctIds.size()) {
            throw new BusinessException(DancerErrorCode.DANCER_NOT_FOUND);
        }
        return dancers;
    }

    private List<Dancer> findCurrentDancers(Long lessonId) {
        return lessonDancerRepository.findAllByLessonIdInOrderByDancerId(List.of(lessonId)).stream()
                .map(LessonDancer::getDancer)
                .toList();
    }

    private void saveGenresAndDancers(Lesson lesson, List<Genre> genres, List<Dancer> dancers) {
        lessonGenreRepository.saveAll(genres.stream().map(genre -> LessonGenre.create(lesson, genre)).toList());
        lessonDancerRepository.saveAll(dancers.stream().map(dancer -> LessonDancer.create(lesson, dancer)).toList());
    }

    private static String joinNames(List<Dancer> dancers) {
        return dancers.stream().map(Dancer::getDisplayName).collect(joining(", "));
    }
}
