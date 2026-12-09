package visitors;

import org.bytedeco.javacpp.PointerPointer;
import org.bytedeco.llvm.LLVM.*;
import virya.grammar.ViryaParser;
import virya.grammar.ViryaParserBaseVisitor;

import java.util.HashMap;

import static org.bytedeco.llvm.global.LLVM.*;

public class CodeGenVisitor extends ViryaParserBaseVisitor<LLVMValueRef> {

    private final LLVMContextRef context;
    private final LLVMModuleRef module;
    private final LLVMBuilderRef builder;

    private LLVMValueRef printfFunction;
    private LLVMTypeRef printfType;

    public HashMap<String, LLVMValueRef> variables = new HashMap<>();

    public CodeGenVisitor() {
        context = LLVMContextCreate();
        module =  LLVMModuleCreateWithNameInContext("Virya", context);
        builder = LLVMCreateBuilderInContext(context);

        generatePrintCode();
    }

    private void generatePrintCode() {
        LLVMTypeRef intType = LLVMInt32TypeInContext(context);
        LLVMTypeRef charPointerType = LLVMPointerType(
                LLVMInt8TypeInContext(context), 0
        );

        PointerPointer<LLVMTypeRef> printfArgs = new PointerPointer<>(1);
        printfArgs.put(0, charPointerType);

        printfType = LLVMFunctionType(
                intType,
                printfArgs,
                1,
                1
        );

        printfFunction = LLVMAddFunction(module, "printf", printfType);
    }

    @Override
    public LLVMValueRef visitFile(ViryaParser.FileContext ctx) {

        //Create basic entry function + block
        LLVMTypeRef functionType = LLVMFunctionType(LLVMInt32TypeInContext(context), (LLVMTypeRef) null, 0, 0);
        LLVMValueRef function = LLVMAddFunction(module, "main", functionType);
        LLVMBasicBlockRef entry = LLVMAppendBasicBlockInContext(context, function, "entry");
        LLVMPositionBuilderAtEnd(builder, entry);

        visitChildren(ctx);

        //close basic function
        LLVMBuildRet(builder, LLVMConstInt(LLVMInt32TypeInContext(context), 0, 0));

        return function;
    }

    @Override
    public LLVMValueRef visitFunctionDeclaration(ViryaParser.FunctionDeclarationContext ctx) {

        //start block

        //visit children to fill up block

        //


        return null;
    }

    @Override
    public LLVMValueRef visitVariableDeclaration(ViryaParser.VariableDeclarationContext ctx) {
        LLVMTypeRef intType = LLVMInt32TypeInContext(context);

        LLVMValueRef pointer = LLVMBuildAlloca(builder, intType, ctx.IDENTIFIER().getText());
        LLVMValueRef value = visit(ctx.expression());
        LLVMBuildStore(builder, value, pointer);

        variables.put(ctx.IDENTIFIER().getText(), pointer);

        return null;
    }

    @Override
    public LLVMValueRef visitVariableAssignment(ViryaParser.VariableAssignmentContext ctx) {
        LLVMValueRef pointer = variables.get(ctx.IDENTIFIER().getText());
        LLVMValueRef value = visit(ctx.expression());

        LLVMBuildStore(builder, value, pointer);

        return null;
    }

    @Override
    public LLVMValueRef visitAddExpression(ViryaParser.AddExpressionContext ctx) {
        LLVMValueRef left = visit(ctx.expression(0));
        LLVMValueRef right = visit(ctx.expression(1));

        return LLVMBuildAdd(builder, left, right, "addtmp");
    }

    @Override
    public LLVMValueRef visitIntegerExpression(ViryaParser.IntegerExpressionContext ctx) {
        LLVMTypeRef intType = LLVMInt32TypeInContext(context);
        long number = Long.parseLong(ctx.INTEGER_VAL().getText());

        return LLVMConstInt(intType, number, 1);
    }

    @Override
    public LLVMValueRef visitVariableExpression(ViryaParser.VariableExpressionContext ctx) {
        LLVMTypeRef intType = LLVMInt32TypeInContext(context);

        LLVMValueRef pointer = variables.get(ctx.IDENTIFIER().getText());

        return LLVMBuildLoad2(builder, intType, pointer, ctx.IDENTIFIER().getText());
    }

    @Override
    public LLVMValueRef visitPrint(ViryaParser.PrintContext ctx) {

        LLVMTypeRef intType = LLVMInt32TypeInContext(context);
        LLVMValueRef value = visit(ctx.expression());
        LLVMValueRef format = LLVMBuildGlobalStringPtr(builder, "%d\n", ".format");

        PointerPointer<LLVMValueRef> args = new PointerPointer<>(2);
        args.put(0, format);
        args.put(1, value);

        return LLVMBuildCall2(builder, printfType, printfFunction, args, 2, "");
    }

    public LLVMModuleRef getModule() {
        return module;
    }

    public void dispose() {
        LLVMDisposeBuilder(builder);
        LLVMDisposeModule(module);
        LLVMContextDispose(context);
    }
}
