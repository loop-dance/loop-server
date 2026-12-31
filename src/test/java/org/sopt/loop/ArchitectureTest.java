package org.sopt.loop;

import static com.tngtech.archunit.base.DescribedPredicate.describe;
import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.properties.CanBeAnnotated.Predicates.annotatedWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMembers;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.AccessTarget.CodeUnitAccessTarget;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.lang.reflect.Parameter;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.global.entity.BaseTimeEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.util.Streamable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** 운영 코드가 지킬 규칙. 맞는 코드가 걸리면 코드를 비틀지 않고 규칙을 고친다. */
@AnalyzeClasses(packages = "org.sopt.loop", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {
    private static final DescribedPredicate<JavaClass> USES_CLIENT =
            describe(
                    "Client를 쓴다",
                    c ->
                            c.getDirectDependenciesFromSelf().stream()
                                    .anyMatch(
                                            d -> d.getTargetClass().getName().matches("org\\.sopt\\.loop\\..*Client")));
    private static final DescribedPredicate<JavaAnnotation<?>> READ_ONLY =
            describe(
                    "@Transactional(readOnly = true)",
                    annotation ->
                            annotation.getRawType().isEquivalentTo(Transactional.class)
                                    && annotation.as(Transactional.class).readOnly());
    private static final Pattern ORDER_BY_ID =
            Pattern.compile("order\\s+by\\s.*\\bid(\\s+(asc|desc))?\\s*$", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern DB_NOW =
            Pattern.compile(
                    "\\bnow\\(|\\bcurrent[_ ](date|time|instant)|\\blocal[_ ]?(date|time)", Pattern.CASE_INSENSITIVE);

    // 폴더와 도메인

    @ArchTest
    static final ArchRule 정해진_폴더에만_둔다 =
            classes()
                    .should()
                    .resideInAnyPackage(
                            "org.sopt.loop",
                            "org.sopt.loop.global..",
                            "org.sopt.loop.domain.*.[controller|service|repository|entity|dto|error|client]")
                    .because("폴더가 늘면 파일을 찾기 어렵다. util, mapper, facade를 만들지 말고 이 폴더 가운데 하나로 옮긴다");

    @ArchTest
    static final ArchRule 호출은_controller_service_repository_순으로만_한다 =
            layeredArchitecture()
                    .consideringOnlyDependenciesInLayers()
                    .layer("controller")
                    .definedBy("..domain.*.controller..")
                    .layer("service")
                    .definedBy("..domain.*.service..")
                    .layer("repository")
                    .definedBy("..domain.*.repository..")
                    .layer("dto")
                    .definedBy("..domain.*.dto..")
                    .layer("엔티티")
                    .definedBy(annotatedWith(Entity.class))
                    .whereLayer("controller")
                    .mayNotBeAccessedByAnyLayer()
                    .whereLayer("service")
                    .mayOnlyBeAccessedByLayers("controller")
                    .whereLayer("repository")
                    .mayOnlyBeAccessedByLayers("service")
                    .whereLayer("엔티티")
                    .mayOnlyBeAccessedByLayers("service", "repository", "dto")
                    .because("Controller는 Service 메서드를 부르고 dto를 받아 그대로 돌려준다. 조회와 변환은 Service로 옮긴다");

    @ArchTest
    static final ArchRule global은_domain을_모른다 =
            noClasses()
                    .that()
                    .resideInAPackage("org.sopt.loop.global..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("org.sopt.loop.domain..")
                    .because("global은 모든 도메인이 함께 쓴다. 도메인이 필요한 코드는 그 도메인 폴더로 옮긴다");

    @ArchTest
    static final ArchRule 다른_도메인의_Repository는_읽기만_한다 =
            noClasses()
                    .should()
                    .accessTargetWhere(
                            describe(
                                    "다른 도메인 Repository의 find, exists, count, getReference가 아닌 메서드",
                                    access ->
                                            isOtherDomain(access)
                                                    && access.getTargetOwner().getSimpleName().endsWith("Repository")
                                                    && !access.getName().matches("(find|exists|count|getReference).*")))
                    .because("등록, 수정, 삭제는 그 도메인의 Service에 메서드를 만들어 부른다");

    // Controller와 요청

    @ArchTest
    static final ArchRule Controller는_dto의_record나_void만_돌려준다 =
            methods()
                    .that()
                    .areMetaAnnotatedWith(RequestMapping.class)
                    .should()
                    .haveRawReturnType(
                            describe(
                                    "도메인 dto 폴더의 record나 void",
                                    type ->
                                            type.isEquivalentTo(void.class)
                                                    || (type.isRecord()
                                                            && resideInAPackage("org.sopt.loop.domain.*.dto")
                                                                    .test(type))))
                    .because(
                            "{ status, data }는 DataResponseAdvice가 감싼다. 목록은 LessonListResponse 같은 record로 감싸고,"
                                    + " 상태 코드는 @ResponseStatus, 쿠키는 HttpServletResponse로 정한다");

    @ArchTest
    static final ArchRule RequestBody에는_Valid를_붙인다 =
            noMethods()
                    .should(
                            ArchCondition.from(
                                    describe(
                                            "@RequestBody에 @Valid가 없다",
                                            method ->
                                                    method.getParameters().stream()
                                                            .anyMatch(parameter ->
                                                                    parameter.isAnnotatedWith(RequestBody.class)
                                                                            && !parameter.isAnnotatedWith(
                                                                                    Valid.class)))))
                    .because("@Valid가 없으면 dto의 검증이 모두 꺼진다. @RequestBody @Valid로 쓴다");

    /** 조회 조건(Search…Request)은 빠진 값에 기본값을 넣는 일이 많아 보지 않는다. */
    @ArchTest
    static final ArchRule 요청의_필드는_Nullable이거나_null을_막는다 =
            fields().that()
                    .areDeclaredInClassesThat()
                    .haveNameMatching(".*\\.dto\\.(?!Search)\\w+Request")
                    .and()
                    .areNotStatic()
                    .and(describe("@Nullable이 없다", field -> !isNullable(field)))
                    .should()
                    .beAnnotatedWith(NotNull.class)
                    .orShould()
                    .beAnnotatedWith(NotBlank.class)
                    .orShould()
                    .beAnnotatedWith(NotEmpty.class)
                    .because(
                            "막지 않은 null은 500이 된다. 없어도 되는 값이면 @Nullable, 꼭 있어야 하면 글자는 @NotBlank,"
                                    + " 목록은 @NotEmpty, 나머지는 @NotNull을 붙인다. int와 boolean은 Integer와 Boolean으로 바꾼다");

    @ArchTest
    static final ArchRule 요청의_글자에는_길이를_적는다 =
            fields().that()
                    .areDeclaredInClassesThat()
                    .haveNameMatching(".*\\.dto\\.\\w+Request")
                    .and()
                    .areNotStatic()
                    .and()
                    .haveRawType(String.class)
                    .should()
                    .beAnnotatedWith(Size.class)
                    .because("길이를 막지 않으면 긴 글이 DB에서 500이 된다. SQL의 길이와 같은 @Size(max = …)를 붙인다");

    /** 내 PC 전용 로그인은 누구로 로그인할지 고르는 주소라 뺀다. */
    @ArchTest
    static final ArchRule 주소로_회원_번호를_받지_않는다 =
            noMethods()
                    .that()
                    .areDeclaredInClassesThat()
                    .haveSimpleNameNotStartingWith("Admin")
                    .and()
                    .areDeclaredInClassesThat()
                    .doNotHaveSimpleName("LocalLoginController")
                    .should(
                            ArchCondition.from(
                                    describe(
                                            "주소나 물음표 뒤에서 memberId를 받는다",
                                            method ->
                                                    Stream.of(method.reflect().getParameters())
                                                            .anyMatch(ArchitectureTest::isMemberIdFromUrl))))
                    .because("번호만 바꾸면 남의 데이터가 보인다. 로그인한 회원은 @AuthenticationPrincipal LoginMember로 받는다");

    // 엔티티와 조회

    @ArchTest
    static final ArchRule 엔티티는_BaseTimeEntity를_상속한다 =
            classes()
                    .that()
                    .areAnnotatedWith(Entity.class)
                    .should()
                    .beAssignableTo(BaseTimeEntity.class)
                    .because("상속하지 않으면 고쳐도 updated_at이 그대로인데 오류가 나지 않는다. extends BaseTimeEntity를 붙인다");

    @ArchTest
    static final ArchRule 연관관계는_LAZY인_ManyToOne만_쓴다 =
            noFields()
                    .should()
                    .beAnnotatedWith(
                            describe(
                                    "LAZY가 아닌 @ManyToOne",
                                    annotation ->
                                            annotation.getRawType().isEquivalentTo(ManyToOne.class)
                                                    && annotation.as(ManyToOne.class).fetch() != FetchType.LAZY))
                    .orShould()
                    .beAnnotatedWith(OneToMany.class)
                    .orShould()
                    .beAnnotatedWith(ManyToMany.class)
                    .orShould()
                    .beAnnotatedWith(OneToOne.class)
                    .orShould()
                    .beAnnotatedWith(ElementCollection.class)
                    .because(
                            "쓰지 않을 때도 매번 조회하거나 반복문에서 쿼리가 늘어난다. @ManyToOne(fetch = FetchType.LAZY)로 쓰고,"
                                    + " 여러 개는 LessonDancer 같은 중간 엔티티를 만들어 그 Repository로 조회한다");

    @ArchTest
    static final ArchRule Modifying은_flush만_켠다 =
            methods()
                    .that()
                    .areAnnotatedWith(Modifying.class)
                    .should()
                    .beAnnotatedWith(
                            describe(
                                    "@Modifying(flushAutomatically = true)",
                                    annotation ->
                                            annotation.getRawType().isEquivalentTo(Modifying.class)
                                                    && annotation.as(Modifying.class).flushAutomatically()
                                                    && !annotation.as(Modifying.class).clearAutomatically()))
                    .because(
                            "clearAutomatically를 켜면 먼저 조회한 엔티티를 고쳐도 오류 없이 저장되지 않는다."
                                    + " @Modifying(flushAutomatically = true)로 적는다");

    @ArchTest
    static final ArchRule Repository에_만든_삭제는_Query로_쓴다 =
            methods()
                    .that()
                    .areDeclaredInClassesThat()
                    .resideInAPackage("..repository..")
                    .and()
                    .haveNameMatching("(delete|remove).*")
                    .should()
                    .beAnnotatedWith(Modifying.class)
                    .because(
                            "이름으로 만든 삭제는 저장보다 늦게 나가, 지우고 다시 넣을 때 유니크 제약에 걸린다."
                                    + " @Modifying과 @Query로 쓰거나, 하나만 지우면 조회한 엔티티를 delete로 지운다");

    @ArchTest
    static final ArchRule 목록을_돌려주는_Repository_메서드는_정렬을_id로_끝낸다 =
            methods()
                    .that()
                    .areDeclaredInClassesThat()
                    .areAssignableTo(Repository.class)
                    .and()
                    .haveRawReturnType(
                            describe(
                                    "List나 Page",
                                    type -> type.isEquivalentTo(List.class) || type.isAssignableTo(Streamable.class)))
                    .should()
                    .haveNameMatching(".*OrderBy.*Id(Asc|Desc)?")
                    .orShould()
                    .beAnnotatedWith(
                            describe("order by가 id로 끝나는 @Query", annotation -> queryMatches(annotation, ORDER_BY_ID)))
                    .because(
                            "PostgreSQL은 정렬이 없거나 값이 같으면 하나를 고친 뒤에 목록의 순서가 바뀐다."
                                    + " findAllByMemberIdOrderByIdDesc나 OrderByStartsAtAscIdAsc처럼 마지막에 id를 적는다");

    /** id로 끝나는지는 여기서 보이지 않는다. 순서를 보는 API 테스트가 맡는다. */
    @ArchTest
    static final ArchRule 목록을_돌려주는_QueryRepository_메서드에는_orderBy가_있다 =
            methods()
                    .that()
                    .arePublic()
                    .and()
                    .areDeclaredInClassesThat()
                    .haveSimpleNameEndingWith("QueryRepository")
                    .and()
                    .haveRawReturnType(List.class)
                    .should(
                            ArchCondition.from(
                                    describe(
                                            "orderBy를 부른다",
                                            method ->
                                                    withCalledInside(method)
                                                            .flatMap(m -> m.getMethodCallsFromSelf().stream())
                                                            .anyMatch(call -> call.getName().equals("orderBy")))))
                    .because("PostgreSQL은 정렬이 없으면 하나를 고친 뒤에 목록의 순서가 바뀐다. orderBy를 적고 마지막은 id로 끝낸다");

    // 시각, 트랜잭션, 쓰지 않는 기능

    /** 외부 업체의 응답은 업체가 정한 모양이라 뺀다. */
    @ArchTest
    static final ArchRule 시각은_LocalDateTime으로_쓴다 =
            noClasses()
                    .that()
                    .resideInAPackage("org.sopt.loop.domain..")
                    .and()
                    .resideOutsideOfPackage("..client..")
                    .should()
                    .dependOnClassesThat(
                            belongToAnyOf(
                                    Instant.class,
                                    OffsetDateTime.class,
                                    ZonedDateTime.class,
                                    Date.class,
                                    Timestamp.class))
                    .because("DB와 코드가 모두 한국 시각이다. 다른 타입을 섞으면 9시간 틀린 값이 오류 없이 저장된다. LocalDateTime으로 바꾼다");

    @ArchTest
    static final ArchRule 현재_시각은_now_clock으로만_얻는다 =
            noClasses()
                    .should()
                    .accessTargetWhere(
                            describe(
                                    "Clock을 넘기지 않은 now",
                                    access ->
                                            access.getTargetOwner().getPackageName().equals("java.time")
                                                    && access.getName().equals("now")
                                                    && access.getTarget() instanceof CodeUnitAccessTarget now
                                                    && now.getRawParameterTypes().stream()
                                                            .noneMatch(type -> type.isEquivalentTo(Clock.class))))
                    .orShould()
                    .callMethod(System.class, "currentTimeMillis")
                    .orShould()
                    .accessTargetWhere(
                            describe(
                                    "QueryDSL이 주는 DB의 현재 시각",
                                    access ->
                                            access.getTargetOwner().getPackageName().startsWith("com.querydsl")
                                                    && access.getName().matches("current(Date|Time|Timestamp)")))
                    .orShould()
                    .callConstructor(Date.class)
                    .because(
                            "테스트에서 시각을 바꿀 수 있어야 한다. Clock을 주입받아 LocalDateTime.now(clock)으로 쓴다."
                                    + " 걸린 시간을 잴 때는 System.nanoTime()을 쓴다");

    @ArchTest
    static final ArchRule Query에_DB의_현재_시각을_쓰지_않는다 =
            methods()
                    .should()
                    .notBeAnnotatedWith(
                            describe("DB의 현재 시각을 쓰는 @Query", annotation -> queryMatches(annotation, DB_NOW)))
                    .because("DB의 시각은 서버에서 9시간 틀린다. Service에서 구한 now를 파라미터로 받는다");

    @ArchTest
    static final ArchRule Service에는_Transactional을_클래스에_붙인다 =
            classes()
                    .that()
                    .resideInAPackage("..service..")
                    .and()
                    .haveSimpleNameEndingWith("Service")
                    .and(not(USES_CLIENT))
                    .should()
                    .beAnnotatedWith(Transactional.class)
                    .because("없으면 엔티티를 고쳐도 저장되지 않는데 오류가 나지 않는다. 클래스에 @Transactional을 붙인다");

    @ArchTest
    static final ArchRule readOnly를_쓰지_않는다 =
            noMembers()
                    .should()
                    .beAnnotatedWith(READ_ONLY)
                    .orShould()
                    .beDeclaredInClassesThat(annotatedWith(READ_ONLY))
                    .because("이 안에서 다른 Service의 저장을 부르면 오류 없이 사라진다. readOnly = true를 지운다");

    @ArchTest
    static final ArchRule Client를_쓰는_클래스에는_Transactional이_없다 =
            noClasses()
                    .that(USES_CLIENT)
                    .should()
                    .dependOnClassesThat()
                    .haveSimpleName("Transactional")
                    .because("외부 응답을 기다리는 동안 DB 연결을 붙잡는다. 저장하는 코드를 다른 Service로 옮기고 호출이 끝난 뒤 부른다");

    private static boolean isMemberIdFromUrl(Parameter parameter) {
        return parameter.getName().equals("memberId")
                && (parameter.isAnnotationPresent(PathVariable.class)
                        || parameter.isAnnotationPresent(RequestParam.class));
    }

    private static boolean queryMatches(JavaAnnotation<?> annotation, Pattern pattern) {
        return annotation.getRawType().isEquivalentTo(Query.class)
                && pattern.matcher(annotation.as(Query.class).value()).find();
    }

    private static boolean isOtherDomain(JavaAccess<?> access) {
        String target = domainOf(access.getTargetOwner());
        return !target.isEmpty() && !target.equals(domainOf(access.getOriginOwner()));
    }

    /** 메서드와, 그 메서드가 부르는 같은 클래스의 메서드. */
    private static Stream<JavaMethod> withCalledInside(JavaMethod method) {
        Stream<JavaMethod> calledInside =
                method.getMethodCallsFromSelf().stream()
                        .filter(call -> call.getTargetOwner().equals(method.getOwner()))
                        .flatMap(call -> call.getTarget().resolveMember().stream());
        return Stream.concat(Stream.of(method), calledInside);
    }

    /** 타입에 붙는 애너테이션이라 areAnnotatedWith로는 보이지 않는다. */
    private static boolean isNullable(JavaField field) {
        return field.reflect().getAnnotatedType().isAnnotationPresent(Nullable.class);
    }

    /** org.sopt.loop.domain.lesson.service이면 lesson, 도메인 밖이면 빈 글자. */
    private static String domainOf(JavaClass c) {
        String[] parts = c.getPackageName().split("\\.");
        return c.getPackageName().startsWith("org.sopt.loop.domain.") ? parts[4] : "";
    }
}
