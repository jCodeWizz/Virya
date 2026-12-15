package main;

import org.bytedeco.llvm.LLVM.LLVMTypeRef;

import java.util.Map;

public record ClassSymbol(
        String name,
        LLVMTypeRef llvmType,
        Map<String, FieldSymbol> fields,
        Map<String, FunctionSymbol> methods
) {}
