package org.sopt.loop.domain.lesson.repository;

import java.time.LocalDateTime;
import java.util.Optional;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/**
 * 삭제한 수업도 행이 남아 있으므로, 수업을 찾는 메서드에는 deletedAt 조건을 넣는다. JpaRepository를 상속하지 않고 쓸 메서드만 적는다. 상속하면 삭제한 수업까지 찾는 findById와 행을
 * 지우는 delete가 생긴다.
 */
public interface LessonRepository extends Repository<Lesson, Long> {
    Lesson save(Lesson lesson);

    Optional<Lesson> findByIdAndDeletedAtIsNull(Long id);

    @EntityGraph(attributePaths = {"song", "studio.region", "coupon"})
    Optional<Lesson> findDetailByIdAndDeletedAtIsNull(Long id);

    /** 삭제한 수업도 센다. 찜 목록에 그 수업의 학원 이름이 나온다. */
    boolean existsByStudioId(Long studioId);

    @Query("select max(l.checkedAt) from Lesson l where l.deletedAt is null")
    Optional<LocalDateTime> findLatestCheckedAt();
}
