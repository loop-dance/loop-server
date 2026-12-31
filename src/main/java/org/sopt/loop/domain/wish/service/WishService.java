package org.sopt.loop.domain.wish.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.lesson.error.LessonErrorCode;
import org.sopt.loop.domain.lesson.repository.LessonRepository;
import org.sopt.loop.domain.lesson.service.LessonSummaryService;
import org.sopt.loop.domain.member.entity.Member;
import org.sopt.loop.domain.member.repository.MemberRepository;
import org.sopt.loop.domain.wish.dto.WishListResponse;
import org.sopt.loop.domain.wish.entity.Wish;
import org.sopt.loop.domain.wish.repository.WishRepository;
import org.sopt.loop.global.error.BusinessException;
import org.sopt.loop.global.error.CommonErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class WishService {
    private final WishRepository wishRepository;
    private final MemberRepository memberRepository;
    private final LessonRepository lessonRepository;
    private final LessonSummaryService lessonSummaryService;
    private final Clock clock;

    public WishListResponse getWishes(Long memberId) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Lesson> lessons =
                wishRepository.findAllByMemberIdOrderById(memberId).stream().map(Wish::getLesson).toList();
        return new WishListResponse(lessonSummaryService.getSummaries(memberId, sortForWishList(lessons, now), now));
    }

    public void createWish(Long memberId, Long lessonId) {
        // 버튼을 빠르게 두 번 눌러도 차례로 처리해 둘 다 성공한다. 탈퇴한 회원의 토큰도 만료될 때까지 여기까지 온다
        Member member =
                memberRepository
                        .findByIdForUpdate(memberId)
                        .orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHENTICATED));
        // 이미 찜했으면 마감된 뒤에도 성공이다
        if (wishRepository.existsByMemberIdAndLessonId(memberId, lessonId)) {
            return;
        }
        Lesson lesson =
                lessonRepository
                        .findByIdAndDeletedAtIsNull(lessonId)
                        .orElseThrow(() -> new BusinessException(LessonErrorCode.LESSON_NOT_FOUND));
        switch (lesson.statusAt(LocalDateTime.now(clock))) {
            case DELETED -> throw new BusinessException(LessonErrorCode.LESSON_NOT_FOUND);
            case ENDED -> throw new BusinessException(LessonErrorCode.LESSON_ENDED);
            case CANCELED -> throw new BusinessException(LessonErrorCode.LESSON_CANCELED);
            case CLOSED -> throw new BusinessException(LessonErrorCode.LESSON_CLOSED);
            case OPEN -> wishRepository.save(Wish.create(member, lesson));
        }
    }

    public void deleteWish(Long memberId, Long lessonId) {
        wishRepository.deleteByMemberIdAndLessonId(memberId, lessonId);
    }

    private static List<Lesson> sortForWishList(List<Lesson> lessons, LocalDateTime now) {
        Stream<Lesson> upcoming =
                lessons.stream()
                        .filter(lesson -> !lesson.hasEnded(now))
                        .sorted(Comparator.comparing(Lesson::getStartsAt).thenComparing(Lesson::getId));
        Stream<Lesson> ended =
                lessons.stream()
                        .filter(lesson -> lesson.hasEnded(now))
                        .sorted(Comparator.comparing(Lesson::getStartsAt).thenComparing(Lesson::getId).reversed());
        return Stream.concat(upcoming, ended).toList();
    }
}
