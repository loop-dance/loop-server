package org.sopt.loop.domain.member.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.global.entity.BaseTimeEntity;
import org.sopt.loop.global.security.LoginRole;

/** 로그인은 프로필을, 다른 기능은 다른 값을 바꾼다. 서로 되돌리지 않게 바뀐 컬럼만 저장한다. */
@Entity
@DynamicUpdate
@Table(name = "members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long kakaoId;

    @Column(nullable = false, length = 50)
    private String nickname;

    @Column(length = 2000)
    private @Nullable String profileImageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LoginRole role;

    @Column(nullable = false)
    private LocalDateTime termsAgreedAt;

    public static Member create(
            Long kakaoId, String nickname, @Nullable String profileImageUrl, LocalDateTime termsAgreedAt) {
        Member member = new Member();
        member.kakaoId = kakaoId;
        member.nickname = nickname;
        member.profileImageUrl = profileImageUrl;
        member.role = LoginRole.MEMBER;
        member.termsAgreedAt = termsAgreedAt;
        return member;
    }

    public void changeProfile(String nickname, @Nullable String profileImageUrl) {
        this.nickname = nickname;
        this.profileImageUrl = profileImageUrl;
    }
}
