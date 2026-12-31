package org.sopt.loop.global.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.metamodel.mapping.SelectableMapping;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.sopt.loop.support.IntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

/** 앱이 켜질 때 하는 검사(ddl-auto: validate)는 타입만 본다. 엔티티와 테이블이 늘어도 고칠 것이 없다. */
class SchemaTest extends IntegrationTest {
    @Autowired JdbcClient db;

    @Test
    void 엔티티와_테이블의_필수와_길이가_같다() {
        // given
        Map<String, DbColumn> dbColumnByName = findDbColumnByName();
        // when
        List<String> differences = new ArrayList<>();

        em.getEntityManagerFactory()
                .unwrap(SessionFactoryImplementor.class)
                .getMappingMetamodel()
                .forEachEntityDescriptor(entity ->
                        entity.forEachSelectable((index, field) -> {
                            String name = entity.getIdentifierTableName() + "." + field.getSelectionExpression();
                            differences.addAll(dbColumnByName.get(name).differencesFrom(field));
                        }));

        // then
        assertThat(differences).isEmpty();
    }

    @Test
    void 시각은_한국_시각의_timestamp이고_만든_시각과_version은_SQL로_넣어도_채워진다() {
        // when
        List<String> wrongColumns =
                findNames(
                        """
                        with columns_to_check as (
                          select table_name::text, column_name::text, is_nullable, column_default, data_type
                          from information_schema.columns
                          where table_schema = current_schema() and table_name <> 'flyway_schema_history')
                        select table_name || '.' || required || ': not null default (now() at time zone ''Asia/Seoul'')'
                        from (select distinct table_name from columns_to_check) tables_to_check
                          cross join unnest(array['created_at', 'updated_at']) required
                        where (table_name, required) not in (
                          select table_name, column_name from columns_to_check
                          where is_nullable = 'NO' and column_default = '(now() AT TIME ZONE ''Asia/Seoul''::text)')
                        union all
                        select table_name || '.' || column_name || ': timestamptz가 아니라 timestamp' from columns_to_check
                        where data_type = 'timestamp with time zone'
                        union all
                        select table_name || '.' || column_name || ': 기본값에 at time zone ''Asia/Seoul''' from columns_to_check
                        where column_default ~* 'now\\(|current_|localtime|_timestamp\\(' and column_default not like '%Asia/Seoul%'
                        union all
                        select table_name || '.version: not null default 0' from columns_to_check
                        where column_name = 'version' and (is_nullable = 'YES' or column_default is distinct from '0')
                        """);

        // then
        assertThat(wrongColumns).isEmpty();
    }

    /** 엔티티에 @Lob을 붙이면 앱이 켜질 때 oid 컬럼을 달라고 한다. oid에는 글이 아니라 번호가 저장되어 SQL로 읽을 수 없다. */
    @Test
    void 긴_글은_oid가_아니라_text로_둔다() {
        // when
        List<String> oidColumns =
                findNames(
                        """
                        select table_name || '.' || column_name || ': @Lob을 지우고 text로 둔다' from information_schema.columns
                        where table_schema = current_schema() and data_type = 'oid'
                        """);

        // then
        assertThat(oidColumns).isEmpty();
    }

    @Test
    void 제약과_인덱스의_이름은_종류와_테이블로_시작한다() {
        // when
        List<String> wrongNames =
                findNames(
                        """
                        with names as (
                          select conrelid::regclass::text as table_name, conname::text as name,
                            case contype when 'u' then 'uk' when 'f' then 'fk' else 'ck' end as kind
                          from pg_constraint
                          where connamespace = current_schema()::regnamespace and contype in ('u', 'f', 'c')
                          union
                          select indrelid::regclass::text, relname::text, case when indisunique then 'uk' else 'idx' end
                          from pg_index join pg_class on pg_class.oid = indexrelid
                          where relnamespace = current_schema()::regnamespace and not indisprimary)
                        select table_name || ': ' || name from names
                        where table_name <> 'flyway_schema_history'
                          and name not like kind || '\\_' || table_name || '\\_%'
                        """);

        // then
        assertThat(wrongNames).isEmpty();
    }

    /** PostgreSQL은 외래 키에 인덱스를 만들어 주지 않는다. 없으면 가리키는 것을 지울 때마다 테이블을 처음부터 끝까지 읽는다. */
    @Test
    void 외래_키에는_인덱스가_있다() {
        // when
        List<String> foreignKeysWithoutIndex =
                findNames(
                        """
                        select conrelid::regclass || ': ' || conname from pg_constraint
                        where connamespace = current_schema()::regnamespace and contype = 'f' and not exists (
                          select from pg_index where indrelid = conrelid and indkey[0] = conkey[1] and indpred is null)
                        """);

        // then
        assertThat(foreignKeysWithoutIndex).isEmpty();
    }

    private List<String> findNames(String sql) {
        return db.sql(sql).query(String.class).list();
    }

    private Map<String, DbColumn> findDbColumnByName() {
        return db
                .sql(
                        """
                        select table_name || '.' || column_name as name, is_nullable = 'YES' as nullable,
                          character_maximum_length as length
                        from information_schema.columns where table_schema = current_schema()
                        """)
                .query(DbColumn.class)
                .list()
                .stream()
                .collect(Collectors.toMap(DbColumn::name, Function.identity()));
    }

    /** length는 varchar에만 있다. */
    record DbColumn(String name, boolean nullable, @Nullable Long length) {
        List<String> differencesFrom(SelectableMapping field) {
            List<String> differences = new ArrayList<>();
            if (nullable != field.isNullable()) {
                differences.add(name + ": 비어 있어도 되는지가 다르다. DB는 " + nullable + ", 엔티티는 " + field.isNullable());
            }
            long fieldLength = Objects.requireNonNullElse(field.getLength(), 255L);
            if (length != null && length != fieldLength) {
                differences.add(name + ": 길이가 다르다. DB는 " + length + ", 엔티티는 " + fieldLength);
            }
            return differences;
        }
    }
}
