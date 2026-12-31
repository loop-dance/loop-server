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
import org.sopt.loop.domain.dancer.entity.Dancer;
import org.sopt.loop.global.entity.BaseTimeEntity;

@Entity
@Table(name = "lesson_dancers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LessonDancer extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dancer_id", nullable = false)
    private Dancer dancer;

    public static LessonDancer create(Lesson lesson, Dancer dancer) {
        LessonDancer lessonDancer = new LessonDancer();
        lessonDancer.lesson = lesson;
        lessonDancer.dancer = dancer;
        return lessonDancer;
    }
}
