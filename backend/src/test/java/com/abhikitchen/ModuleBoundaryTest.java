package com.abhikitchen;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A module may use another module only through its public service interface and DTOs. */
class ModuleBoundaryTest {

    private static final List<String> MODULES = List.of(
            "auth", "users", "customers", "addresses", "categories", "menu", "cart", "orders",
            "payments", "coupons", "delivery", "tracking", "notifications", "reviews", "reports", "integrations");

    private final JavaClasses classes = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages("com.abhikitchen");

    @Test
    void modulesKeepRepositoriesAndEntitiesPrivate() {
        for (String module : MODULES) {
            String root = "com.abhikitchen." + module;
            noClasses().that().resideOutsideOfPackage(root + "..")
                    .should().dependOnClassesThat().resideInAnyPackage(root + "..repository..", root + "..domain..")
                    .allowEmptyShould(true)
                    .check(classes);
        }
    }
}
