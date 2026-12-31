package org.sopt.loop.domain.lesson.repository;

import java.util.Collection;
import java.util.List;
import org.sopt.loop.domain.lesson.entity.LessonDancer;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface LessonDancerRepository extends JpaRepository<LessonDancer, Long> {
    @EntityGraph(attributePaths = "dancer")
    List<LessonDancer> findAllByLessonIdInOrderByDancerId(Collection<Long> lessonIds);

    @Modifying(flushAutomatically = true)
    @Query("delete from LessonDancer l where l.lesson.id = :lessonId")
    void deleteByLessonId(Long lessonId);
}
