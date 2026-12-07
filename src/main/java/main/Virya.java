
package main;

import org.antlr.v4.runtime.*;
import org.bytedeco.javacpp.BytePointer;

import org.bytedeco.javacpp.Pointer;
import org.bytedeco.javacpp.PointerPointer;
import org.bytedeco.llvm.LLVM.*;
import util.Utils;
import virya.grammar.ViryaLexer;
import virya.grammar.ViryaParser;
import visitors.CodeGenVisitor;

import static org.bytedeco.llvm.global.LLVM.*;

import java.nio.file.Files;
import java.nio.file.Path;

public class Virya {

    public static void main(String[] args) throws Exception {
        CodeGenVisitor codeGen = new CodeGenVisitor();

        try {
            LLVMValueRef function = codeGen.visit(Utils.parseTree("programs/simple.vy"));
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

            LLVMGenericValueRef result = LLVMRunFunction(engine, function, 0, (PointerPointer) null);
            System.out.println("add(40, 2) = " + LLVMGenericValueToInt(result, 0));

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
