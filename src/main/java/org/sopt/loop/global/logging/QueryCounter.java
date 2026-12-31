package org.sopt.loop.global.logging;

import java.util.Map;
import org.hibernate.cfg.JdbcSettings;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.stereotype.Component;

/** 요청 하나가 JPA로 실행한 SQL의 수를 센다. RequestLogFilter가 요청 로그에 남긴다. */
@Component
class QueryCounter implements StatementInspector, HibernatePropertiesCustomizer {
    private final transient ThreadLocal<Integer> count = ThreadLocal.withInitial(() -> 0);

    @Override
    public void customize(Map<String, Object> properties) {
        properties.put(JdbcSettings.STATEMENT_INSPECTOR, this);
    }

    @Override
    public String inspect(String sql) {
        count.set(count.get() + 1);
        return sql;
    }

    /** 지금까지 센 수를 돌려주고 0으로 되돌린다. */
    int reset() {
        int queries = count.get();
        count.remove();
        return queries;
    }
}
