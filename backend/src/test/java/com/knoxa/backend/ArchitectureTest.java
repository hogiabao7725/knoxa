package com.knoxa.backend;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.GeneralCodingRules;
import java.util.Set;

@SuppressWarnings("unused")
@AnalyzeClasses(
		packages = "com.knoxa.backend",
		importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

	private static final String FEATURES_PREFIX = "com.knoxa.backend.features.";
	private static final Set<String> ALLOWED_CROSS_FEATURE_SUBPACKAGES =
			Set.of("service", "dto", "event");

	@ArchTest
	static final ArchRule commonMustNotDependOnInfraOrFeatures =
			noClasses()
					.that()
					.resideInAPackage("..common..")
					.should()
					.dependOnClassesThat()
					.resideInAnyPackage("..infra..", "..features..")
					.allowEmptyShould(true)
					.because("common must stay independent from infra and features");

	@ArchTest
	static final ArchRule infraMustNotDependOnFeatures =
			noClasses()
					.that()
					.resideInAPackage("..infra..")
					.should()
					.dependOnClassesThat()
					.resideInAPackage("..features..")
					.allowEmptyShould(true)
					.because("infra holds reusable technical integrations and must not depend on features");

	@ArchTest
	static final ArchRule controllersMustNotDependOnRepositories =
			noClasses()
					.that()
					.resideInAPackage("..controller..")
					.should()
					.dependOnClassesThat()
					.resideInAPackage("..repository..")
					.allowEmptyShould(true)
					.because("controllers must delegate to services, never access repositories directly");

	@ArchTest
	static final ArchRule controllersMustNotDependOnEntities =
			noClasses()
					.that()
					.resideInAPackage("..controller..")
					.should()
					.dependOnClassesThat()
					.resideInAPackage("..entity..")
					.allowEmptyShould(true)
					.because("controllers must use DTOs and never expose entities");

	@ArchTest
	static final ArchRule featuresMustOnlyAccessOtherFeaturesViaPublicContracts =
			classes()
					.that()
					.resideInAPackage("..features..")
					.should(onlyDependOnAllowedCrossFeaturePackages())
					.allowEmptyShould(true)
					.because(
							"cross-feature access is only allowed through another feature's service, dto, or event packages");

	@ArchTest
	static final ArchRule featuresMustBeFreeOfCycles =
			slices()
					.matching("com.knoxa.backend.features.(*)..")
					.should()
					.beFreeOfCycles()
					.allowEmptyShould(true)
					.because("circular dependencies between features are forbidden");

	@ArchTest
	static final ArchRule noFieldInjection =
			GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION.allowEmptyShould(true);

	@ArchTest
	static final ArchRule noStandardStreams =
			GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS.allowEmptyShould(true);

	private static ArchCondition<JavaClass> onlyDependOnAllowedCrossFeaturePackages() {
		return new ArchCondition<>("only depend on service/dto/event packages of other features") {
			@Override
			public void check(JavaClass origin, ConditionEvents events) {
				String originFeature = extractFeatureName(origin.getPackageName());
				if (originFeature == null) {
					return;
				}
				for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
					JavaClass target = dependency.getTargetClass();
					String targetPackage = target.getPackageName();
					String targetFeature = extractFeatureName(targetPackage);
					if (targetFeature == null || originFeature.equals(targetFeature)) {
						continue;
					}
					String subpackage = extractFeatureSubpackage(targetPackage, targetFeature);
					if (subpackage == null || !ALLOWED_CROSS_FEATURE_SUBPACKAGES.contains(subpackage)) {
						String message =
								String.format(
										"Class %s (feature '%s') illegally depends on %s (feature '%s', subpackage '%s')",
										origin.getName(),
										originFeature,
										target.getName(),
										targetFeature,
										subpackage == null ? "<root>" : subpackage);
						events.add(SimpleConditionEvent.violated(dependency, message));
					}
				}
			}
		};
	}

	private static String extractFeatureName(String packageName) {
		if (!packageName.startsWith(FEATURES_PREFIX)) {
			return null;
		}
		String remainder = packageName.substring(FEATURES_PREFIX.length());
		int dotIndex = remainder.indexOf('.');
		return dotIndex >= 0 ? remainder.substring(0, dotIndex) : remainder;
	}

	private static String extractFeatureSubpackage(String packageName, String featureName) {
		String prefix = FEATURES_PREFIX + featureName + ".";
		if (!packageName.startsWith(prefix)) {
			return null;
		}
		String remainder = packageName.substring(prefix.length());
		int dotIndex = remainder.indexOf('.');
		return dotIndex >= 0 ? remainder.substring(0, dotIndex) : remainder;
	}
}
