package com.jilet.brickz.gateway.architecture.exception.handler.internal.library;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import org.springframework.stereotype.Component;

@AnalyzeClasses(packages = "com.jilet.brickz.gateway.exception.handler.internal",
        importOptions = ImportOption.DoNotIncludeTests.class)
public class ErrorHandlerComponentsArchTest {

    @ArchTest
    public static final ArchRule errorHandlersShouldBeComponents = ArchRuleDefinition.classes()
            .that().resideInAPackage("..gateway.exception.handler.internal..")
            .and().haveSimpleNameEndingWith("ErrorHandler")
            .should().beAnnotatedWith(Component.class)
            .because("Error handler components should be annotated with @Component for Spring to detect them.");

}
