package eu.europa.ec.simpl.domebridge;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** The layers of the Bridge: adapters depend on the application, the application on the domain, never back. */
@AnalyzeClasses(packages = "eu.europa.ec.simpl.domebridge", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    private static final String BASE = "eu.europa.ec.simpl.domebridge.";

    @ArchTest
    static final ArchRule DOMAIN_IS_PLAIN_JAVA = noClasses()
            .that()
            .resideInAPackage(BASE + "domain..")
            .should()
            .dependOnClassesThat()
            .resideOutsideOfPackages("java..", BASE + "domain..");

    @ArchTest
    static final ArchRule APPLICATION_KNOWS_NO_ADAPTER = noClasses()
            .that()
            .resideInAPackage(BASE + "application..")
            .should()
            .dependOnClassesThat()
            .resideInAnyPackage(BASE + "adapter..", "org.apache.camel..", "okhttp3..", "java.sql..");

    @ArchTest
    static final ArchRule INBOUND_KNOWS_NO_OUTBOUND = noClasses()
            .that()
            .resideInAPackage(BASE + "adapter.in..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage(BASE + "adapter.out..");

    @ArchTest
    static final ArchRule ONLY_THE_DOME_ADAPTER_SPEAKS_TO_DOME = noClasses()
            .that()
            .resideOutsideOfPackage(BASE + "adapter.out.dome..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("okhttp3..");

    @ArchTest
    static final ArchRule CONSTRUCTOR_INJECTION =
            noFields().should().beAnnotatedWith("org.springframework.beans.factory.annotation.Autowired");
}
