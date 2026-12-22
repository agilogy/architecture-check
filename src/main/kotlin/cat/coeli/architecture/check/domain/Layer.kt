package cat.coeli.architecture.check.domain

/**
 * From the most abstract to the most concrete. Code may depend on its own layer and on the layers
 * above it.
 */
enum class Layer {
    /** General-purpose code, with no business meaning and no infrastructure. */
    Helper,
    /** Business types and rules. */
    Domain,
    /** The mapping between domain types and the shapes they travel in: JSON, Avro, GraphQL. */
    Protocol,
    /** Adapters to the outside world: databases, HTTP APIs, files, the environment, the console. */
    Infrastructure;

    internal fun mayDependOn(target: Layer): Boolean = target <= this
}

private val LAYER_SEGMENTS =
    mapOf(
        "domain" to Layer.Domain,
        "protocol" to Layer.Protocol,
        "infrastructure" to Layer.Infrastructure,
    )

/**
 * The layer of one of our packages is named by its deepest `domain`, `protocol` or `infrastructure`
 * segment, so `x.domain.alerts` is Domain, `x.json.protocol` Protocol and
 * `x.infrastructure.postgres` Infrastructure. A package with none of them holds helpers.
 */
internal fun layerOf(packageName: String): Layer =
    packageName.split('.').mapNotNull { LAYER_SEGMENTS[it] }.lastOrNull() ?: Layer.Helper

/**
 * A class placed in Protocol or Infrastructure that needs nothing of it belongs higher up. Domain
 * and Helper can't be told apart.
 */
internal fun isPlacedTooLow(declared: Layer, needed: Layer): Boolean =
    declared > Layer.Domain && needed < declared
