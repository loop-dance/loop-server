package org.sopt.loop.domain.genre.repository;

import static org.sopt.loop.domain.genre.entity.QGenre.genre;
import static org.sopt.loop.domain.lesson.entity.QLesson.lesson;
import static org.sopt.loop.domain.lesson.entity.QLessonGenre.lessonGenre;

import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.genre.entity.Genre;
import org.sopt.loop.domain.lesson.repository.LessonConditions;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class GenreQueryRepository {
    private final JPAQueryFactory queryFactory;

    /** 시작하지 않은 수업이 있는 장르. 세부 장르만 붙은 수업도 있어 그 상위 장르를 함께 찾는다. */
    public List<Genre> findAllWithUpcomingLesson(LocalDateTime now) {
        return queryFactory
                .selectFrom(genre)
                .where(
                        JPAExpressions.selectOne()
                                .from(lessonGenre)
                                .join(lessonGenre.lesson, lesson)
                                .where(
                                        lessonGenre.genre.eq(genre).or(lessonGenre.genre.parent.eq(genre)),
                                        LessonConditions.isUpcoming(lesson, now))
                                .exists())
                .orderBy(genre.displayOrder.asc(), genre.id.asc())
                .fetch();
    }
}
