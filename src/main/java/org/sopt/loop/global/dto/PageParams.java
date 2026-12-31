package org.sopt.loop.global.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/** 목록을 나누는 값. page는 0부터다. page에 끝이 없으면 건너뛸 행의 수가 int를 넘어 500이 된다. */
public record PageParams(@Min(0) @Max(10_000) Integer page, @Min(1) @Max(100) Integer size) {
    public PageParams {
        page = Objects.requireNonNullElse(page, 0);
        size = Objects.requireNonNullElse(size, 20);
    }

    public Pageable toPageable() {
        return PageRequest.of(page, size);
    }

    public boolean hasNext(long totalCount) {
        return (page + 1L) * size < totalCount;
    }
}
