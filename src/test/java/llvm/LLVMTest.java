package llvm;

import org.bytedeco.javacpp.PointerPointer;
import org.junit.Test;

import org.bytedeco.javacpp.BytePointer;
import org.bytedeco.llvm.LLVM.*;

import static org.bytedeco.llvm.global.LLVM.*;

public class LLVMTest {


    @Test
    public void test() {
        LLVMContextRef context = LLVMContextCreate();
        LLVMModuleRef module =  LLVMModuleCreateWithNameInContext("Virya", context);
        LLVMBuilderRef builder = LLVMCreateBuilderInContext(context);

        try {
            LLVMTypeRef intType = LLVMInt32TypeInContext(context);

            PointerPointer<LLVMTypeRef> parameters = new PointerPointer<>(2);
            parameters.put(0, intType);
            parameters.put(1, intType);

            LLVMTypeRef functionType = LLVMFunctionType(intType, parameters, 2, 0);

            LLVMValueRef function = LLVMAddFunction(module, "add", functionType);
            LLVMBasicBlockRef entry = LLVMAppendBasicBlockInContext(context, function, "entry");
            LLVMPositionBuilderAtEnd(builder, entry);

            // Create references to param values
            LLVMValueRef a = LLVMGetParam(function, 0);
            LLVMValueRef b = LLVMGetParam(function, 1);
            LLVMValueRef result = LLVMBuildAdd(builder, a, b, "result");

            LLVMBuildRet(builder, result);
            BytePointer ir = LLVMPrintModuleToString(module);
            System.out.println(ir.getString());
        } finally {
            LLVMDisposeBuilder(builder);
            LLVMDisposeModule(module);
            LLVMContextDispose(context);
        }
    }
}
