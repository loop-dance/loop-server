package org.sopt.loop.support;

import java.time.LocalDateTime;
import org.sopt.loop.domain.coupon.entity.Coupon;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.song.entity.Song;
import org.sopt.loop.domain.studio.entity.Studio;

/** 결과에 영향을 주는 값만 이어 적고 create로 끝낸다. 적지 않으면 내일 19:30에 시작하는 신청 가능한 수업이다. */
public class LessonFixture {
    private final Studio studio;
    private Song song;
    private Coupon coupon;
    private LocalDateTime startsAt = LocalDateTime.of(2027, 1, 21, 19, 30);
    private LocalDateTime endsAt = startsAt.plusMinutes(90);
    private Integer difficulty;
    private Integer price;
    private String onsiteGuide;
    private boolean closed;
    private boolean canceled;
    private boolean deleted;

    private LessonFixture(Studio studio) {
        this.studio = studio;
    }

    public static LessonFixture lesson(Studio studio) {
        return new LessonFixture(studio);
    }

    public LessonFixture song(Song song) {
        this.song = song;
        return this;
    }

    public LessonFixture coupon(Coupon coupon) {
        this.coupon = coupon;
        return this;
    }

    public LessonFixture startsAt(LocalDateTime startsAt) {
        this.startsAt = startsAt;
        this.endsAt = startsAt.plusMinutes(90);
        return this;
    }

    public LessonFixture endsAt(LocalDateTime endsAt) {
        this.startsAt = endsAt.minusMinutes(90);
        this.endsAt = endsAt;
        return this;
    }

    public LessonFixture time(LocalDateTime startsAt, LocalDateTime endsAt) {
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        return this;
    }

    public LessonFixture difficulty(Integer difficulty) {
        this.difficulty = difficulty;
        return this;
    }

    public LessonFixture price(Integer price) {
        this.price = price;
        return this;
    }

    public LessonFixture onsiteGuide(String onsiteGuide) {
        this.onsiteGuide = onsiteGuide;
        return this;
    }

    public LessonFixture closed() {
        this.closed = true;
        return this;
    }

    public LessonFixture canceled() {
        this.canceled = true;
        return this;
    }

    public LessonFixture deleted() {
        this.deleted = true;
        return this;
    }

    public Lesson create() {
        Lesson lesson =
                Lesson.create(
                        studio,
                        song,
                        coupon,
                        startsAt,
                        endsAt,
                        difficulty,
                        price,
                        null,
                        null,
                        "https://apply.test/1",
                        onsiteGuide,
                        LocalDateTime.of(2027, 1, 19, 12, 0));
        lesson.changeStatus(closed, canceled);
        if (deleted) {
            lesson.delete(LocalDateTime.of(2027, 1, 19, 12, 0));
        }
        return lesson;
    }
}
