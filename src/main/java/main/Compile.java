package main;

import org.antlr.v4.runtime.tree.ParseTree;
import org.bytedeco.llvm.LLVM.LLVMBuilderRef;
import org.bytedeco.llvm.LLVM.LLVMContextRef;
import org.bytedeco.llvm.LLVM.LLVMModuleRef;
import org.bytedeco.llvm.LLVM.LLVMValueRef;
import util.Utils;
import visitors.CodeGenVisitor;
import visitors.TypeVisitor;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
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

    public Collection<FunctionSymbol> functionSymbols() {
        return functions.values();
    }

    public Collection<ClassSymbol> classSymbols() {
        return classes.values();
    }

    public FunctionSymbol getFunction(String name) {
        if (functions.containsKey(name)) {
            return functions.get(name);
        }

        throw new IllegalStateException("Global function not found: " + name);
    }

    public ClassSymbol getClass(String name) {
        if (classes.containsKey(name)) {
            return classes.get(name);
        }

        throw new IllegalStateException("Class not found: " + name);
    }

    public void addFunction(FunctionSymbol function) {
        if (functions.containsKey(function.name())) {
            throw new IllegalStateException("Duplicate function name: " + function.name());
        }

        functions.put(function.name(), function);
    }

    public void addClass(ClassSymbol classSymbol) {
        if (classes.containsKey(classSymbol.getName())) {
            throw new IllegalStateException("Duplicate class name: " + classSymbol.getName());
        }

        classes.put(classSymbol.getName(), classSymbol);
    }
}
