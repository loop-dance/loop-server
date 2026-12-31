package org.sopt.loop.domain.lesson.repository;

import java.util.Collection;
import java.util.List;
import org.sopt.loop.domain.lesson.entity.LessonGenre;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface LessonGenreRepository extends JpaRepository<LessonGenre, Long> {
    @EntityGraph(attributePaths = "genre")
    List<LessonGenre> findAllByLessonIdInOrderByGenreId(Collection<Long> lessonIds);

    @Modifying(flushAutomatically = true)
    @Query("delete from LessonGenre l where l.lesson.id = :lessonId")
    void deleteByLessonId(Long lessonId);
}
