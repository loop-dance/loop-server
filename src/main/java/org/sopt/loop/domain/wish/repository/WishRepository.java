package org.sopt.loop.domain.wish.repository;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.wish.entity.Wish;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface WishRepository extends JpaRepository<Wish, Long> {
    boolean existsByMemberIdAndLessonId(Long memberId, Long lessonId);

    /** 이 가운데 회원이 찜한 수업의 번호. 로그인하지 않았으면(memberId가 null) 비어 있다. */
    @Query("select w.lesson.id from Wish w where w.member.id = :memberId and w.lesson.id in :lessonIds")
    Set<Long> findAllLessonIds(@Nullable Long memberId, Collection<Long> lessonIds);

    @EntityGraph(attributePaths = {"lesson.song", "lesson.studio.region", "lesson.coupon"})
    List<Wish> findAllByMemberIdOrderById(Long memberId);

    @Modifying(flushAutomatically = true)
    @Query("delete from Wish w where w.member.id = :memberId and w.lesson.id = :lessonId")
    void deleteByMemberIdAndLessonId(Long memberId, Long lessonId);
}
