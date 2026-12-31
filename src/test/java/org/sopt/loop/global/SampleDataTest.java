package org.sopt.loop.global;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.sopt.loop.support.IntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** 테이블을 바꾸고 예제 SQL을 안 고치면 셋의 PC와 dev에서 앱이 켜지지 않는다. */
class SampleDataTest extends IntegrationTest {
    @Autowired JdbcConnectionDetails connection;

    @Test
    void 예제_SQL은_새_DB에도_들어가고_다시_들어가면_고친_예제를_되돌린다() {
        // given
        DataSource schema = connectTo("sample");
        var db = JdbcClient.create(schema);
        migrate(schema, "classpath:db/migration", "classpath:db/sample");
        db.sql("update lessons set closed = true, onsite_guide = '1층', deleted_at = checked_at where id = 11").update();
        db.sql("update lesson_dancers set dancer_id = 1 where lesson_id = 11").update();
        db.sql("update banners set visible = false where id = 1").update();
        db.sql("delete from flyway_schema_history where version is null").update(); // 앱을 다시 켜면 예제 파일의 첫 줄이 달라지는 것과 같다

        // when
        migrate(schema, "classpath:db/migration", "classpath:db/sample");

        // then
        assertThat(db.sql("select count(*) from lessons where starts_at > now()").query(Long.class).single())
                .isPositive();
        assertThat(
                        db.sql(
                                        """
                                        select concat_ws(',', closed, coalesce(onsite_guide, '없음'), deleted_at is null, dancer_id)
                                        from lessons join lesson_dancers on lesson_id = lessons.id where lessons.id = 11
                                        """)
                                .query(String.class)
                                .list())
                .containsExactly("f,없음,t,3");
        assertThat(db.sql("select visible from banners where id = 1").query(Boolean.class).single()).isTrue();
    }

    /** SQL에 번호를 직접 적으면 PostgreSQL은 다음 번호를 옮기지 않는다. 그대로 두면 앱의 첫 저장이 번호가 겹쳐 실패한다. */
    @Test
    void SQL이_번호를_적어_넣은_테이블에_앱이_저장해도_번호가_겹치지_않는다() {
        // given
        DataSource schema = connectTo("ids");

        // when
        migrate(schema, "classpath:db/migration");
        List<String> afterMigration = findTablesWithUsedNextId(schema);
        migrate(schema, "classpath:db/migration", "classpath:db/sample");
        List<String> afterSample = findTablesWithUsedNextId(schema);

        // then
        assertThat(afterMigration).isEmpty();
        assertThat(afterSample).isEmpty();
    }

    /** 다른 테스트가 쓰는 테이블과 섞이지 않게 같은 DB에 스키마를 하나 더 만든다. */
    private DataSource connectTo(String schema) {
        String url = connection.getJdbcUrl() + "&currentSchema=" + schema;
        return new DriverManagerDataSource(url, connection.getUsername(), connection.getPassword());
    }

    private static void migrate(DataSource schema, String... locations) {
        Flyway.configure().dataSource(schema).locations(locations).load().migrate();
    }

    private static List<String> findTablesWithUsedNextId(DataSource schema) {
        var db = JdbcClient.create(schema);
        return db
                .sql(
                        """
                        select table_name from information_schema.columns
                        where table_schema = current_setting('search_path') and is_identity = 'YES'
                        """)
                .query(String.class)
                .list()
                .stream()
                .filter(table ->
                        db.sql(
                                        "select coalesce(max(id), 0) >= nextval(pg_get_serial_sequence('%s', 'id')) from %s"
                                                .formatted(table, table))
                                .query(Boolean.class)
                                .single())
                .toList();
    }
}
