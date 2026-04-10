package com.jilet.brickz.gateway.architecture.general;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;


@AnalyzeClasses(packages = "com.jilet.brickz.gateway",
        importOptions = ImportOption.DoNotIncludeTests.class)
public class CorrectTransactionalAnnotationArchTest {

    @ArchTest
    public static final ArchRule transactional_should_be_spring = ArchRuleDefinition.noMethods()
                    .should().beAnnotatedWith(jakarta.transaction.Transactional.class)
                    .because("Use org.springframework.transaction.annotation.Transactional instead of jakarta.transaction.Transactional");

}
