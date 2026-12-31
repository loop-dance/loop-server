package org.sopt.loop.domain.member.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.sopt.loop.domain.member.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByKakaoId(Long kakaoId);

    /** 트랜잭션이 끝날 때까지 같은 회원의 다른 요청을 기다리게 한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m where m.id = :id")
    Optional<Member> findByIdForUpdate(Long id);
}
