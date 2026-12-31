package org.sopt.loop.domain.lesson.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.sopt.loop.domain.genre.entity.Genre;
import org.sopt.loop.global.entity.BaseTimeEntity;

@Entity
@Table(name = "lesson_genres")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LessonGenre extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "genre_id", nullable = false)
    private Genre genre;

    public static LessonGenre create(Lesson lesson, Genre genre) {
        LessonGenre lessonGenre = new LessonGenre();
        lessonGenre.lesson = lesson;
        lessonGenre.genre = genre;
        return lessonGenre;
    }
}
