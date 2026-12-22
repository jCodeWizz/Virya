package main;

import org.bytedeco.llvm.LLVM.LLVMValueRef;

public record VariableSymbol(Type type, LLVMValueRef pointer) {
}
