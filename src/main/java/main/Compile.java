package main;

import org.antlr.v4.runtime.tree.ParseTree;
import org.bytedeco.llvm.LLVM.LLVMBuilderRef;
import org.bytedeco.llvm.LLVM.LLVMContextRef;
import org.bytedeco.llvm.LLVM.LLVMModuleRef;
import org.bytedeco.llvm.LLVM.LLVMValueRef;
import util.Utils;
import visitors.CodeGenVisitor;
import visitors.TypeVisitor;

import java.util.HashMap;
import java.util.Map;

import static org.bytedeco.llvm.global.LLVM.*;

public class Compile {

    private final LLVMContextRef context;
    private final LLVMModuleRef module;
    private final LLVMBuilderRef builder;

    private final Map<String, FunctionSymbol> functions;
    private final Map<String, ClassSymbol> classes;

    public Compile() {
        context = LLVMContextCreate();
        module = LLVMModuleCreateWithNameInContext("Virya", context);
        builder = LLVMCreateBuilderInContext(context);

        functions = new HashMap<>();
        classes = new HashMap<>();
    }

    public LLVMValueRef file(String file) {
        ParseTree tree = Utils.parseTree(file);
        TypeVisitor type = new TypeVisitor(this);
        type.visit(tree);
        CodeGenVisitor codeGen = new CodeGenVisitor(this);
        return codeGen.visit(tree);
    }

    public void dispose() {
        LLVMDisposeBuilder(builder);
        LLVMDisposeModule(module);
        LLVMContextDispose(context);
    }

    public LLVMModuleRef module() {
        return module;
    }

    public LLVMContextRef context() {
        return context;
    }

    public LLVMBuilderRef builder() {
        return builder;
    }

    public Map<String, FunctionSymbol> functionSymbols() {
        return functions;
    }

    public Map<String, ClassSymbol> classSymbols() {
        return classes;
    }
}
