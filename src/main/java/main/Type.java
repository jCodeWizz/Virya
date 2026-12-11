package main;

import org.bytedeco.llvm.LLVM.LLVMContextRef;
import org.bytedeco.llvm.LLVM.LLVMTypeRef;

import static org.bytedeco.llvm.global.LLVM.*;

public enum Type {
    INT,
    FLOAT,
    STRING,
    BOOLEAN,
    VOID,
    UNKNOWN;

    public static LLVMTypeRef toLLVMType(Type type, LLVMContextRef context) {
        return switch (type) {
            case INT -> LLVMInt32TypeInContext(context);
            case FLOAT -> LLVMFloatTypeInContext(context);
            case STRING -> LLVMPointerType(
                    LLVMInt8TypeInContext(context), 0
            );
            case BOOLEAN -> LLVMInt1TypeInContext(context);
            case VOID -> LLVMVoidTypeInContext(context);
            default -> null;
        };
    }
}