package cat.coeli.architecture.check.infrastructure

import org.objectweb.asm.ClassReader
import org.objectweb.asm.Type
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.InvokeDynamicInsnNode

/**
 * A lambda or a function reference turned into an instance of the interface [interfaceName],
 * implementing its [method] of [parameterCount] parameters.
 */
internal data class SamConversion(
    val interfaceName: String,
    val method: String,
    val parameterCount: Int,
)

/**
 * The SAM conversions in the bytecode of a class: an `invokedynamic` of `LambdaMetafactory` with no
 * class implementing the interface, which ArchUnit doesn't show.
 */
internal fun samConversionsOf(classFile: ByteArray): Set<SamConversion> =
    ClassNode()
        .also {
            ClassReader(classFile).accept(it, ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES)
        }
        .methods
        .asSequence()
        .flatMap { it.instructions }
        .filterIsInstance<InvokeDynamicInsnNode>()
        .filter { it.bsm.owner == "java/lang/invoke/LambdaMetafactory" }
        .map { call ->
            SamConversion(
                interfaceName = Type.getReturnType(call.desc).className,
                method = call.name,
                // The first bootstrap argument is the type of the interface's method.
                parameterCount = (call.bsmArgs.first() as Type).argumentTypes.size,
            )
        }
        .toSet()
