package org.sopt.loop.domain.studio.repository;

import static org.sopt.loop.domain.region.entity.QRegion.region;
import static org.sopt.loop.domain.studio.entity.QStudio.studio;

import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.studio.dto.SearchStudioRequest;
import org.sopt.loop.domain.studio.entity.Studio;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class StudioQueryRepository {
    private final JPAQueryFactory queryFactory;

    public List<Studio> findAllByRequest(SearchStudioRequest request, Pageable pageable) {
        return queryFactory
                .selectFrom(studio)
                .join(studio.region, region)
                .fetchJoin()
                .where(matches(request))
                .orderBy(studio.id.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
    }

    public long countByRequest(SearchStudioRequest request) {
        Long count = queryFactory.select(studio.count()).from(studio).where(matches(request)).fetchOne();
        return Objects.requireNonNull(count);
    }

    /** null인 조건은 QueryDSL이 뺀다. */
    private static @Nullable BooleanExpression matches(SearchStudioRequest request) {
        return request.keyword() == null ? null : studio.searchText.contains(request.keyword());
    }
}
