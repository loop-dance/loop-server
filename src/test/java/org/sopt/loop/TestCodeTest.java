package org.sopt.loop;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** 테스트 코드가 지킬 규칙. ArchitectureTest는 운영 코드만 읽으므로 따로 둔다. */
@AnalyzeClasses(packages = "org.sopt.loop", importOptions = ImportOption.OnlyIncludeTests.class)
class TestCodeTest {

    @ArchTest
    static final ArchRule 테스트에_Transactional을_붙이지_않는다 =
            noClasses()
                    .that()
                    .doNotHaveSimpleName("ArchitectureTest") // 운영 코드의 @Transactional을 검사한다
                    .should()
                    .dependOnClassesThat()
                    .haveSimpleName("Transactional")
                    .because("저장되지 않는 버그를 숨긴다. 지우면 된다. 데이터는 IntegrationTest가 테스트마다 비운다");

    @ArchTest
    static final ArchRule Spring_설정과_가짜는_IntegrationTest에만_둔다 =
            noClasses()
                    .that()
                    .doNotHaveSimpleName("IntegrationTest")
                    .should()
                    .dependOnClassesThat()
                    .haveNameMatching(
                            ".*\\.(MockitoBean|MockitoSpyBean|SpringBootTest|WebMvcTest|DataJpaTest|TestPropertySource|DirtiesContext|mockito\\.(Mock|Spy|InjectMocks))")
                    .because(
                            "테스트마다 Spring을 다시 띄워 느려진다. 외부 API의 Client는 IntegrationTest에 두고 상속받아 쓴다."
                                    + " Service와 Repository는 가짜로 바꾸지 않는다");

    @ArchTest
    static final ArchRule 가짜로_바꾸는_것은_외부_API의_Client뿐이다 =
            fields().that()
                    .areAnnotatedWith("org.springframework.test.context.bean.override.mockito.MockitoBean")
                    .should()
                    .haveRawType(simpleNameEndingWith("Client"))
                    .because("Service나 Repository를 가짜로 바꾸면 쿼리와 저장이 틀려도 통과한다. @Autowired로 바꾸고 데이터를 저장해 부른다");

    @ArchTest
    static final ArchRule API_테스트는_응답을_우리_DTO로_읽지_않는다 =
            noClasses()
                    .that()
                    .haveNameMatching(".*ApiTest(\\$.*)?")
                    .should()
                    .dependOnClassesThat()
                    .haveNameMatching("org\\.sopt\\.loop\\..*Response")
                    .because("응답의 이름이 바뀌면 읽는 쪽도 함께 바뀌어 통과한다. assertData나 idsOf로 이름을 글자로 적는다");
}
