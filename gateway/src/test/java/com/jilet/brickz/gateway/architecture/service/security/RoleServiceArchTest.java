package com.jilet.brickz.gateway.architecture.service.security;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import org.springframework.transaction.annotation.Transactional;

@AnalyzeClasses(packages = "com.jilet.brickz.gateway.service.security",
        importOptions = ImportOption.DoNotIncludeTests.class)
public class RoleServiceArchTest {

    @ArchTest
    public static final ArchRule shouldBeAnnotatedWithTransactional = ArchRuleDefinition.methods()
            .that().areDeclaredInClassesThat()
            .haveSimpleName("RoleService")
            .and()
                .haveName("createRole")
                .or()
                .haveName("deleteRole")
            .should().beAnnotatedWith(Transactional.class)
            .because("Methods that add or remove roles to/from the database should be annotated with org.springframework.transaction.annotation.Transactional as they need to emit events to the event listener to trigger role cache reloading.");

}
