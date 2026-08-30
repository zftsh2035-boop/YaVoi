package io.github.nexalloy.morphe.youtube.video.videoid

import io.github.nexalloy.morphe.AccessFlags
import io.github.nexalloy.morphe.Fingerprint
import io.github.nexalloy.morphe.InstructionLocation.MatchAfterImmediately
import io.github.nexalloy.morphe.InstructionLocation.MatchAfterWithin
import io.github.nexalloy.morphe.Opcode
import io.github.nexalloy.morphe.findMethodDirect
import io.github.nexalloy.morphe.literal
import io.github.nexalloy.morphe.methodCall
import io.github.nexalloy.morphe.opcode

/** Runtime translation of Morphe's current YouTube 21.34-compatible fingerprint. */
private object VideoIdParentFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "[L",
    parameters = listOf("L"),
    filters = listOf(literal(524288L)),
)

internal object VideoIdFingerprint : Fingerprint(
    classFingerprint = VideoIdParentFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
    filters = listOf(
        methodCall(opcode = Opcode.INVOKE_INTERFACE, returnType = "Ljava/lang/String;"),
        opcode(Opcode.MOVE_RESULT_OBJECT, location = MatchAfterImmediately()),
        methodCall(
            smali = "Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
            location = MatchAfterWithin(6),
        ),
        opcode(Opcode.RETURN_VOID, location = MatchAfterImmediately()),
    ),
)

val videoIdFingerprint = findMethodDirect { VideoIdFingerprint.run() }

val PlayerResponseModel_getVideoId = findMethodDirect {
    videoIdFingerprint().let { method ->
        method.invokes.distinct().single {
            it.returnTypeName == "java.lang.String" && it.declaredClass == method.paramTypes[0] // PlayerResponseModel, interface
        }
    }
}

//val videoIdBackgroundPlayFingerprint = fingerprint {
//    accessFlags(AccessFlags.DECLARED_SYNCHRONIZED, AccessFlags.FINAL, AccessFlags.PUBLIC)
//    returns("V")
//    parameters("L")
//    opcodes(
//        Opcode.IF_EQZ,
//        Opcode.INVOKE_INTERFACE,
//        Opcode.MOVE_RESULT_OBJECT,
//        Opcode.IPUT_OBJECT,
//        Opcode.MONITOR_EXIT,
//        Opcode.RETURN_VOID,
//        Opcode.MONITOR_EXIT,
//        Opcode.RETURN_VOID
//    )
//    // The target snippet of code is buried in a huge switch block and the target method
//    // has been changed many times by YT which makes identifying it more difficult than usual.
//    custom { method, classDef ->
//        // Access flags changed in 19.36
//        AccessFlags.FINAL.isSet(method.accessFlags) &&
//                AccessFlags.DECLARED_SYNCHRONIZED.isSet(method.accessFlags) &&
//                classDef.methods.count() == 17 &&
//                method.implementation != null &&
//                method.indexOfPlayerResponseModelString() >= 0
//    }
//
//}
//
//val videoIdParentFingerprint = fingerprint {
//    accessFlags(AccessFlags.PUBLIC, AccessFlags.FINAL)
//    returns("[L")
//    parameters("L")
//    literal { 524288L }
//}
