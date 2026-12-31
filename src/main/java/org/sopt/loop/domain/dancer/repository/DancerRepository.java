package org.sopt.loop.domain.dancer.repository;

import java.util.Collection;
import java.util.List;
import org.sopt.loop.domain.dancer.entity.Dancer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DancerRepository extends JpaRepository<Dancer, Long> {
    List<Dancer> findAllByIdInOrderById(Collection<Long> dancerIds);
}
