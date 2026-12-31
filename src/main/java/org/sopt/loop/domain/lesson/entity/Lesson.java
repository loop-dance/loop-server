package org.sopt.loop.domain.lesson.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.coupon.entity.Coupon;
import org.sopt.loop.domain.lesson.error.LessonErrorCode;
import org.sopt.loop.domain.song.entity.Song;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.global.entity.BaseTimeEntity;
import org.sopt.loop.global.error.BusinessException;

@Entity
@Table(name = "lessons")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Lesson extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "studio_id", nullable = false)
    private Studio studio;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "song_id")
    private @Nullable Song song;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coupon_id")
    private @Nullable Coupon coupon;

    @Column(nullable = false)
    private LocalDateTime startsAt;

    @Column(nullable = false)
    private LocalDateTime endsAt;

    private @Nullable Integer difficulty;

    private @Nullable Integer price;

    private @Nullable String refundPolicy;

    @Column(length = 2000)
    private @Nullable String imageUrl;

    @Column(length = 2000)
    private @Nullable String applyUrl;

    private @Nullable String onsiteGuide;

    @Column(nullable = false)
    private boolean closed;

    @Column(nullable = false)
    private boolean canceled;

    private @Nullable LocalDateTime deletedAt;

    private @Nullable LocalDateTime previousStartsAt;

    private @Nullable LocalDateTime previousEndsAt;

    private @Nullable String previousDancerNames;

    @Column(nullable = false)
    private LocalDateTime checkedAt;

    @Version
    @Column(nullable = false)
    private long version;

    public static Lesson create(
            Studio studio,
            @Nullable Song song,
            @Nullable Coupon coupon,
            LocalDateTime startsAt,
            LocalDateTime endsAt,
            @Nullable Integer difficulty,
            @Nullable Integer price,
            @Nullable String refundPolicy,
            @Nullable String imageUrl,
            @Nullable String applyUrl,
            @Nullable String onsiteGuide,
            LocalDateTime checkedAt) {
        checkTime(startsAt, endsAt);
        checkApplyMethod(applyUrl, onsiteGuide);
        checkCoupon(coupon, studio);

        Lesson lesson = new Lesson();
        lesson.studio = studio;
        lesson.song = song;
        lesson.coupon = coupon;
        lesson.startsAt = startsAt;
        lesson.endsAt = endsAt;
        lesson.difficulty = difficulty;
        lesson.price = price;
        lesson.refundPolicy = refundPolicy;
        lesson.imageUrl = imageUrl;
        lesson.applyUrl = applyUrl;
        lesson.onsiteGuide = onsiteGuide;
        lesson.checkedAt = checkedAt;
        return lesson;
    }

    /** 신청할 수 있는지(OPEN)는 조회 조건 LessonConditions.isOpen과 답이 같아야 한다. */
    public LessonStatus statusAt(LocalDateTime now) {
        if (isDeleted()) {
            return LessonStatus.DELETED;
        }
        if (hasEnded(now)) {
            return LessonStatus.ENDED;
        }
        if (canceled) {
            return LessonStatus.CANCELED;
        }
        if (closed) {
            return LessonStatus.CLOSED;
        }
        return LessonStatus.OPEN;
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    /** 시작 시각이 되면 종료다. 휴강하거나 마감하거나 삭제한 수업도 같다. */
    public boolean hasEnded(LocalDateTime now) {
        return !startsAt.isAfter(now);
    }

    public boolean isSubstituted(LocalDateTime now) {
        return previousDancerNames != null && statusAt(now) == LessonStatus.OPEN;
    }

    public boolean isRescheduled(LocalDateTime now) {
        return previousStartsAt != null && statusAt(now) == LessonStatus.OPEN;
    }

    /** 조회 조건 LessonConditions.isCouponAvailable과 답이 같아야 한다. */
    public boolean isCouponAvailable(LocalDateTime now) {
        return coupon != null && !coupon.isSoldOut() && statusAt(now) == LessonStatus.OPEN;
    }

    public boolean isHeldAt(LocalDateTime startsAt, LocalDateTime endsAt) {
        return this.startsAt.equals(startsAt) && this.endsAt.equals(endsAt);
    }

    public void changeStatus(boolean closed, boolean canceled) {
        this.closed = closed;
        this.canceled = canceled;
    }

    /** 바로 전 시각으로 되돌리면 시간 변경이 아니다. */
    public void reschedule(LocalDateTime startsAt, LocalDateTime endsAt) {
        checkTime(startsAt, endsAt);
        if (isHeldAt(startsAt, endsAt)) {
            return;
        }
        boolean restored = startsAt.equals(previousStartsAt) && endsAt.equals(previousEndsAt);
        this.previousStartsAt = restored ? null : this.startsAt;
        this.previousEndsAt = restored ? null : this.endsAt;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
    }

    /** 댄서는 LessonDancer에 있어 이름만 받는다. 바로 전 댄서로 되돌리면 대강이 아니다. */
    public void substitute(String currentDancerNames, String newDancerNames) {
        if (newDancerNames.equals(currentDancerNames)) {
            return;
        }
        this.previousDancerNames = newDancerNames.equals(previousDancerNames) ? null : currentDancerNames;
    }

    public void changeApplyMethod(@Nullable String applyUrl, @Nullable String onsiteGuide) {
        checkApplyMethod(applyUrl, onsiteGuide);
        this.applyUrl = applyUrl;
        this.onsiteGuide = onsiteGuide;
    }

    public void changeDetails(
            @Nullable Song song,
            @Nullable Coupon coupon,
            @Nullable Integer difficulty,
            @Nullable Integer price,
            @Nullable String refundPolicy,
            @Nullable String imageUrl) {
        checkCoupon(coupon, studio);
        this.song = song;
        this.coupon = coupon;
        this.difficulty = difficulty;
        this.price = price;
        this.refundPolicy = refundPolicy;
        this.imageUrl = imageUrl;
    }

    public void markChecked(LocalDateTime checkedAt) {
        this.checkedAt = checkedAt;
    }

    /** 찜한 회원의 찜 목록에는 계속 보여야 해서 행을 지우지 않고 삭제한 시각만 남긴다. */
    public void delete(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }

    private static void checkTime(LocalDateTime startsAt, LocalDateTime endsAt) {
        if (!endsAt.isAfter(startsAt)) {
            throw new BusinessException(LessonErrorCode.LESSON_TIME_INVALID);
        }
    }

    private static void checkCoupon(@Nullable Coupon coupon, Studio studio) {
        if (coupon != null && !Objects.equals(coupon.getStudio().getId(), studio.getId())) {
            throw new BusinessException(LessonErrorCode.LESSON_COUPON_INVALID);
        }
    }

    private static void checkApplyMethod(@Nullable String applyUrl, @Nullable String onsiteGuide) {
        if (applyUrl == null && onsiteGuide == null) {
            throw new BusinessException(LessonErrorCode.LESSON_APPLY_METHOD_REQUIRED);
        }
    }
}
