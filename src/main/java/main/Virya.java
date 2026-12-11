
package main;

import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.ParseTree;
import org.bytedeco.javacpp.BytePointer;

import org.bytedeco.javacpp.Pointer;
import org.bytedeco.javacpp.PointerPointer;
import org.bytedeco.llvm.LLVM.*;
import util.Utils;
import virya.grammar.ViryaLexer;
import virya.grammar.ViryaParser;
import visitors.CodeGenVisitor;
import visitors.TypeVisitor;

import static org.bytedeco.llvm.global.LLVM.*;

import java.nio.file.Files;
import java.nio.file.Path;

public class Virya {

    public static void main(String[] args) throws Exception {

        ParseTree tree = Utils.parseTree("programs/simple.vy");

        TypeVisitor type = new TypeVisitor();
        type.visit(tree);
        CodeGenVisitor codeGen = new CodeGenVisitor(type.getScopes(), type.getFunctionSymbols());
        LLVMValueRef function = codeGen.visit(tree);

        try {
            BytePointer ir = LLVMPrintModuleToString(codeGen.getModule());

            LLVMModuleRef mod = codeGen.getModule();

            // JIT and run
            LLVMLinkInMCJIT();
            LLVMInitializeNativeTarget();
            LLVMInitializeNativeAsmPrinter();

            LLVMExecutionEngineRef engine = new LLVMExecutionEngineRef();
            BytePointer error = new BytePointer((Pointer) null);
            if (LLVMCreateExecutionEngineForModule(engine, mod, error) != 0) {
                System.err.println("JIT failed: " + error.getString());
                return;
            }

            LLVMGenericValueRef valueRef = LLVMRunFunction(engine, function, 0, (PointerPointer) null);
            System.out.println("Return code: " + LLVMGenericValueToInt(valueRef, 1));
            try {
                System.out.println(ir.getString());
            } finally {
                LLVMDisposeMessage(ir);
            }

        } finally {
            codeGen.dispose();
        }
    }
}
