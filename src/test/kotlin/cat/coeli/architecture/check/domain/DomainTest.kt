package cat.coeli.architecture.check.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LayerTest {
    @Test
    fun theDeepestLayerSegmentNamesThePackagesLayer() {
        val layers =
            listOf(
                    "a.domain.alerts",
                    "a.json.protocol",
                    "a.infrastructure.postgres",
                    "a.domain.infrastructure",
                    "a.protocol.domain",
                    "a.utils",
                )
                .map { layerOf(it) }

        assertEquals(
            listOf(
                Layer.Domain,
                Layer.Protocol,
                Layer.Infrastructure,
                Layer.Infrastructure,
                Layer.Domain,
                Layer.Helper,
            ),
            layers,
        )
    }

    @Test
    fun aLayerMayDependOnItselfAndOnTheLayersAboveIt() {
        val allowed =
            Layer.entries.associateWith { origin ->
                Layer.entries.filter { origin.mayDependOn(it) }
            }

        assertEquals(
            mapOf(
                Layer.Helper to listOf(Layer.Helper),
                Layer.Domain to listOf(Layer.Helper, Layer.Domain),
                Layer.Protocol to listOf(Layer.Helper, Layer.Domain, Layer.Protocol),
                Layer.Infrastructure to Layer.entries,
            ),
            allowed,
        )
    }

    @Test
    fun onlyProtocolOrInfrastructureThatNeedsNothingOfItIsPlacedTooLow() {
        assertTrue(isPlacedTooLow(Layer.Infrastructure, Layer.Domain))
        assertTrue(isPlacedTooLow(Layer.Infrastructure, Layer.Protocol))
        assertTrue(isPlacedTooLow(Layer.Protocol, Layer.Domain))
        assertFalse(isPlacedTooLow(Layer.Infrastructure, Layer.Infrastructure))
        assertFalse(isPlacedTooLow(Layer.Protocol, Layer.Protocol))
        assertFalse(isPlacedTooLow(Layer.Domain, Layer.Helper))
    }
}

class CatalogueTest {
    private val catalogue =
        Catalogue(
            "com.example",
            mapOf(
                "java" to Layer.Helper,
                "java.lang.System" to Layer.Infrastructure,
                "java.lang.System#lineSeparator" to Layer.Helper,
                "kotlin.random.Random" to Layer.Infrastructure,
            ),
        )

    @Test
    fun theMostPreciseEntryWins() {
        val layers =
            listOf(
                catalogue.libraryLayerOf("java.lang.String", "java.lang"),
                catalogue.libraryLayerOf("java.lang.System", "java.lang", "getenv"),
                catalogue.libraryLayerOf("java.lang.System", "java.lang", "lineSeparator"),
                catalogue.libraryLayerOf("kotlin.random.Random\$Default", "kotlin.random"),
            )

        assertEquals(
            listOf(Layer.Helper, Layer.Infrastructure, Layer.Helper, Layer.Infrastructure),
            layers,
        )
    }

    @Test
    fun aLibraryNoEntryCoversHasNoLayer() {
        assertNull(catalogue.libraryLayerOf("org.example.Thing", "org.example"))
    }
}

class GraphsTest {
    @Test
    fun cyclesAreTheGroupsOfNodesThatReachEachOther() {
        val cycles =
            cyclesOf(
                mapOf(
                    "a" to setOf("b"),
                    "b" to setOf("c", "d"),
                    "c" to setOf("a"),
                    "d" to setOf("e"),
                    "e" to setOf("d"),
                ),
            )

        assertEquals(listOf(listOf("a", "b", "c"), listOf("d", "e")), cycles)
    }

    @Test
    fun aGraphWithoutCyclesHasNone() {
        assertEquals(emptyList(), cyclesOf(mapOf("a" to setOf("b"), "b" to setOf("c"))))
    }

    @Test
    fun aClassNeedsTheDeepestLayerOfWhatItReachesDirectlyOrNot() {
        val needed =
            neededLayersOf(
                libraryLayers = mapOf("adapter" to Layer.Infrastructure, "rule" to Layer.Domain),
                dependencies =
                    mapOf(
                        "service" to setOf("rule"),
                        "wiring" to setOf("service", "adapter"),
                        "util" to emptySet(),
                    ),
            )

        assertEquals(
            mapOf(
                "adapter" to Layer.Infrastructure,
                "rule" to Layer.Domain,
                "service" to Layer.Domain,
                "wiring" to Layer.Infrastructure,
                "util" to Layer.Helper,
            ),
            needed,
        )
    }
}

class VisibilityTest {
    private fun verdict(
        current: Visibility = Visibility.Public,
        uses: Set<UseScope>,
        overriders: Set<UseScope> = emptySet(),
        canBePrivate: Boolean = true,
        isApp: Boolean = false,
    ) =
        verdictOf(
            current = current,
            uses = uses,
            overriders = overriders,
            canBePrivate = canBePrivate,
            isApp = isApp,
        )

    @Test
    fun aMemberUsedOnlyWhereItIsDeclaredCanBePrivate() {
        assertEquals(
            Verdict.TooVisible(Visibility.Public, Visibility.Private),
            verdict(uses = setOf(UseScope.Declaration)),
        )
    }

    @Test
    fun anOpenMemberCanBeNoNarrowerThanInternal() {
        assertEquals(
            Verdict.TooVisible(Visibility.Public, Visibility.Internal),
            verdict(uses = setOf(UseScope.Declaration), canBePrivate = false),
        )
    }

    @Test
    fun aMemberOverriddenInAnotherModuleMustBePublic() {
        assertNull(verdict(uses = setOf(UseScope.Module), overriders = setOf(UseScope.OtherModule)))
    }

    @Test
    fun inAnAppPublicIsAsGoodAsInternal() {
        assertNull(verdict(uses = setOf(UseScope.Module), isApp = true))
    }

    @Test
    fun aMemberAsNarrowAsItsUsesNeedIsFine() {
        assertNull(
            verdict(
                current = Visibility.Internal,
                uses = setOf(UseScope.Module, UseScope.Declaration),
            ),
        )
    }

    @Test
    fun aMemberOnlyOtherModulesTestsUseIsUnused() {
        assertEquals(
            Verdict.Unused(isUsedOnlyByTestsOfOtherModules = true),
            verdict(uses = setOf(UseScope.OtherModuleTest)),
        )
        assertEquals(
            Verdict.Unused(isUsedOnlyByTestsOfOtherModules = false),
            verdict(uses = emptySet()),
        )
    }
}

class SourceTextsTest {
    @Test
    fun aModulesRootPackageIsItsNameWithItsDashesAsDots() {
        assertEquals(
            "com.example.schema.infrastructure.http",
            rootPackageOf("com.example", "schema-infrastructure-http"),
        )
    }

    @Test
    fun aDashedModulesPackagesAreCheckedAgainstItsNestedRoot() {
        val outside =
            packagesOutsideRootOf(
                "com.example",
                "schema-domain",
                setOf(
                    "com.example.schema.domain",
                    "com.example.schema.domain.alerts",
                    "com.example.schema.infrastructure",
                    "com.example.schemadomain",
                ),
            )

        assertEquals(
            listOf("com.example.schema.infrastructure", "com.example.schemadomain"),
            outside,
        )
    }

    @Test
    fun aPackageOutsideTheRootIsCutWhereItLeavesIt() {
        val outside =
            packagesOutsideRootOf(
                "com.example",
                "weather",
                setOf(
                    "com.example.weather.domain",
                    "com.example.other.domain",
                    "com.example.other.x",
                    "org.x",
                ),
            )

        assertEquals(listOf("com.example.other", "org"), outside)
    }

    @Test
    fun stringDependenciesAreNamedWithoutTheirVersion() {
        val found =
            stringDependenciesOf(
                """
                dependencies {
                    implementation(libs.ktor.client.core)
                    implementation(platform("org.junit:junit-bom:6.0.0"))
                    // implementation("com.example:commented-out:1.0")
                    testImplementation(testFixtures(project(":alertsrepository")))
                    jvmArgs("--enable-native-access=ALL-UNNAMED")
                }
                """
                    .trimIndent(),
            )

        assertEquals(
            listOf(
                TextFinding("implementation org.junit:junit-bom", 3),
                TextFinding("project :alertsrepository", 5),
            ),
            found,
        )
    }

    @Test
    fun everySuppressionButTheAllowedOnesIsForbidden() {
        val found =
            forbiddenSuppressionsOf(
                """
                @file:Suppress("MagicNumber")
                // @Suppress("Commented")
                @Suppress("Allowed", "detekt:LongMethod")
                fun x() = Unit
                """
                    .trimIndent(),
                allowed = setOf("Allowed"),
            )

        assertEquals(
            listOf(TextFinding("MagicNumber", 1), TextFinding("detekt:LongMethod", 3)),
            found,
        )
    }

    @Test
    fun aSuppressionInsideAStringIsText() {
        val tripleQuote = "\"".repeat(3)
        val found =
            forbiddenSuppressionsOf(
                listOf(
                        """val text = "@Suppress(\"InString\")"""",
                        "val raw = $tripleQuote",
                        """    @Suppress("InRawString")""",
                        tripleQuote,
                        """@Suppress("Real")""",
                        "fun y() = Unit",
                    )
                    .joinToString("\n"),
                allowed = emptySet(),
            )

        assertEquals(listOf(TextFinding("Real", 5)), found)
    }
}

class ExcludedPackagesTest {
    private val excluded = ExcludedPackages(setOf("com.example"))

    @Test
    fun aPackageIsExcludedWithItsSubpackages() {
        assertTrue("com.example" in excluded)
        assertTrue("com.example.sample" in excluded)
    }

    @Test
    fun aPackageThatOnlySharesThePrefixIsNotExcluded() {
        assertFalse("com.examples" in excluded)
        assertFalse("com" in excluded)
    }
}
