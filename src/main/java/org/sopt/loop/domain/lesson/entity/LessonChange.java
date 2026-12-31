package org.sopt.loop.domain.lesson.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.song.entity.Song;
import org.sopt.loop.global.entity.BaseTimeEntity;

/** 운영자가 한 번 저장한 변경 하나. 바뀐 것만 적고 나머지는 null이다. */
@Entity
@Table(name = "lesson_changes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LessonChange extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    private @Nullable Boolean canceled;

    private @Nullable LocalDateTime previousStartsAt;

    private @Nullable LocalDateTime previousEndsAt;

    private @Nullable String previousDancerNames;

    /** 비어 있던 곡이 채워졌으면 true. 곡은 수업에서 조회한다. */
    private @Nullable Boolean songRevealed;

    /** 새로 바꿀 값을 받아 지금 값과 다른 것만 적는다. 바뀌기 전 값을 담으므로 수업을 고치기 전에 부른다. */
    public static LessonChange create(
            Lesson lesson,
            @Nullable Song song,
            boolean canceled,
            LocalDateTime startsAt,
            LocalDateTime endsAt,
            String currentDancerNames,
            String newDancerNames) {
        LessonChange lessonChange = new LessonChange();
        lessonChange.lesson = lesson;
        if (lesson.getSong() == null && song != null) {
            lessonChange.songRevealed = true;
        }
        if (lesson.isCanceled() != canceled) {
            lessonChange.canceled = canceled;
        }
        if (!lesson.isHeldAt(startsAt, endsAt)) {
            lessonChange.previousStartsAt = lesson.getStartsAt();
            lessonChange.previousEndsAt = lesson.getEndsAt();
        }
        if (!newDancerNames.equals(currentDancerNames)) {
            lessonChange.previousDancerNames = currentDancerNames;
        }
        return lessonChange;
    }

    public boolean isEmpty() {
        return canceled == null && previousStartsAt == null && previousDancerNames == null && songRevealed == null;
    }
}
