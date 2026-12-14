package visitors;

import main.FunctionSymbol;
import main.Scopes;
import main.Type;
import org.bytedeco.javacpp.PointerPointer;
import org.bytedeco.llvm.LLVM.*;
import virya.grammar.ViryaParser;
import virya.grammar.ViryaParserBaseVisitor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.bytedeco.llvm.global.LLVM.*;

public class CodeGenVisitor extends ViryaParserBaseVisitor<LLVMValueRef> {

    private final LLVMContextRef context;
    private final LLVMModuleRef module;
    private final LLVMBuilderRef builder;

    private LLVMValueRef printfFunction;
    private LLVMTypeRef printfType;

    public Scopes<LLVMValueRef> variables = new Scopes<>();

    private final Scopes scopes;
    private final Map<String, FunctionSymbol> functions;

    public CodeGenVisitor(Scopes scopes, Map<String, FunctionSymbol> functions) {
        this.scopes = scopes;
        this.functions = functions;

        System.out.println(functions);

        context = LLVMContextCreate();
        module = LLVMModuleCreateWithNameInContext("Virya", context);
        builder = LLVMCreateBuilderInContext(context);

        generatePrintCode();
        generateFunctionHeaders();
    }

    private void generateFunctionHeaders() {
        for (FunctionSymbol f : functions.values()) {
            PointerPointer<LLVMTypeRef> args = new PointerPointer<>(f.parameterTypes().size());
            for (int i = 0; i < f.parameterTypes().size(); i++) {
                args.put(i, Type.toLLVMType(f.parameterTypes().get(i), context));
            }

            LLVMTypeRef functionType = LLVMFunctionType(Type.toLLVMType(f.returnType(), context), args, f.parameterTypes().size(), 0);
            LLVMValueRef function = LLVMAddFunction(module, f.name(), functionType);
            LLVMBasicBlockRef entry = LLVMAppendBasicBlockInContext(context, function, "entry");
            LLVMPositionBuilderAtEnd(builder, entry);
        }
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
        visitChildren(ctx);

        return LLVMGetNamedFunction(module, "main");
    }

    @Override
    public LLVMValueRef visitScope(ViryaParser.ScopeContext ctx) {
        variables.open();

        visitChildren(ctx);

        variables.close();

        return null;
    }

    @Override
    public LLVMValueRef visitFunctionDeclaration(ViryaParser.FunctionDeclarationContext ctx) {

        FunctionSymbol f = functions.get(ctx.IDENTIFIER().getText());

        LLVMValueRef function = LLVMGetNamedFunction(module, f.name());
        LLVMBasicBlockRef entry = LLVMGetEntryBasicBlock(function);
        LLVMPositionBuilderAtEnd(builder, entry);

        variables.open();

        for (int i = 0; i < f.parameterIds().size(); i++) {

            String name = f.parameterIds().get(i);

            LLVMTypeRef type = Type.toLLVMType(f.parameterTypes().get(i), context);

            LLVMValueRef argument = LLVMGetParam(function, i);
            LLVMValueRef pointer = LLVMBuildAlloca(builder, type, name);

            LLVMBuildStore(builder, argument, pointer);

            variables.put(name, pointer);
        }

        visit(ctx.scope()); //TODO: last child always has to be a return statement?

        variables.close();

        return function;
    }

    @Override
    public LLVMValueRef visitReturn(ViryaParser.ReturnContext ctx) {

        LLVMValueRef value = visit(ctx.expression());

        LLVMBuildRet(builder, value);

        return null;
    }

    @Override
    public LLVMValueRef visitFor(ViryaParser.ForContext ctx) {

        LLVMValueRef function = LLVMGetBasicBlockParent(LLVMGetInsertBlock(builder));
        visit(ctx.assignment());

        LLVMBasicBlockRef conditionBlock = LLVMAppendBasicBlockInContext(context, function, "condition");
        LLVMBasicBlockRef forBlock = LLVMAppendBasicBlockInContext(context, function, "for");
        LLVMBasicBlockRef assignmentBlock = LLVMAppendBasicBlockInContext(context, function, "assignment");
        LLVMBasicBlockRef endBlock = LLVMAppendBasicBlockInContext(context, function, "end");
        LLVMBuildBr(builder, conditionBlock);

        LLVMPositionBuilderAtEnd(builder, conditionBlock);
        LLVMValueRef result = visit(ctx.equalityExpression());
        LLVMBuildCondBr(builder, result, forBlock, endBlock);

        LLVMPositionBuilderAtEnd(builder, forBlock);
        visit(ctx.scope());
        LLVMBuildBr(builder, assignmentBlock);

        LLVMPositionBuilderAtEnd(builder, assignmentBlock);
        visit(ctx.variableAssignment());
        LLVMBuildBr(builder, conditionBlock);

        LLVMPositionBuilderAtEnd(builder, endBlock);

        return null;
    }

    @Override
    public LLVMValueRef visitWhile(ViryaParser.WhileContext ctx) {

        LLVMValueRef function = LLVMGetBasicBlockParent(LLVMGetInsertBlock(builder));

        LLVMBasicBlockRef conditionBlock = LLVMAppendBasicBlockInContext(context, function, "condition");
        LLVMBasicBlockRef whileBlock = LLVMAppendBasicBlockInContext(context, function, "while");
        LLVMBasicBlockRef endBlock = LLVMAppendBasicBlockInContext(context, function, "end");

        LLVMBuildBr(builder, conditionBlock);

        LLVMPositionBuilderAtEnd(builder, conditionBlock);
        LLVMValueRef result = visit(ctx.equalityExpression());
        LLVMBuildCondBr(builder, result, whileBlock, endBlock);

        LLVMPositionBuilderAtEnd(builder, whileBlock);
        visit(ctx.scope());
        if (LLVMGetBasicBlockTerminator(LLVMGetInsertBlock(builder)) == null) { LLVMBuildBr(builder, conditionBlock); }

        LLVMPositionBuilderAtEnd(builder, endBlock);

        return null;
    }

    @Override
    public LLVMValueRef visitIf(ViryaParser.IfContext ctx) {

        LLVMValueRef result = visit(ctx.equalityExpression());
        LLVMValueRef function = LLVMGetBasicBlockParent(LLVMGetInsertBlock(builder));

        LLVMBasicBlockRef ifBlock = LLVMAppendBasicBlockInContext(context, function, "if");
        LLVMBasicBlockRef elseBlock = LLVMAppendBasicBlockInContext(context, function, "else");
        LLVMBasicBlockRef endBlock = LLVMAppendBasicBlockInContext(context, function, "end");
        LLVMBuildCondBr(builder, result, ifBlock, elseBlock);

        LLVMPositionBuilderAtEnd(builder, ifBlock);
        visit(ctx.scope(0));

        if (LLVMGetBasicBlockTerminator(LLVMGetInsertBlock(builder)) == null) { LLVMBuildBr(builder, endBlock); }

        LLVMPositionBuilderAtEnd(builder, elseBlock);

        if (ctx.scope().size() > 1) {
            visit(ctx.scope(1));
        }

        if (LLVMGetBasicBlockTerminator(LLVMGetInsertBlock(builder)) == null) { LLVMBuildBr(builder, endBlock); }

        LLVMPositionBuilderAtEnd(builder, endBlock);
        return null;
    }

    @Override
    public LLVMValueRef visitVariableDeclaration(ViryaParser.VariableDeclarationContext ctx) {
        LLVMTypeRef type = Type.toLLVMType(Type.valueOf(ctx.type().getText().toUpperCase()), context);

        LLVMValueRef value = visit(ctx.expression());
        LLVMValueRef pointer = LLVMBuildAlloca(builder, type, ctx.IDENTIFIER().getText());
        LLVMBuildStore(builder, value, pointer);

        variables.put(ctx.IDENTIFIER().getText(), pointer);

        return pointer;
    }

    @Override
    public LLVMValueRef visitIncrease(ViryaParser.IncreaseContext ctx) {
        LLVMTypeRef intType = LLVMInt32TypeInContext(context);

        LLVMValueRef pointer = variables.get(ctx.IDENTIFIER().getText());
        LLVMValueRef current = LLVMBuildLoad2(builder, intType, pointer, "current");
        LLVMValueRef increase = LLVMConstInt(intType, Long.parseLong(ctx.INTEGER_VAL().getText()), 1);

        LLVMValueRef newValue = LLVMBuildAdd(builder, current, increase, "new");
        LLVMBuildStore(builder, newValue, pointer);

        return null;
    }

    @Override
    public LLVMValueRef visitIncreaseOne(ViryaParser.IncreaseOneContext ctx) {
        LLVMTypeRef intType = LLVMInt32TypeInContext(context);

        LLVMValueRef pointer = variables.get(ctx.IDENTIFIER().getText());
        LLVMValueRef current = LLVMBuildLoad2(builder, intType, pointer, "current");
        LLVMValueRef increase = LLVMConstInt(intType, 1, 1);

        LLVMValueRef newValue = LLVMBuildAdd(builder, current, increase, "new");
        LLVMBuildStore(builder, newValue, pointer);

        return null;
    }

    @Override
    public LLVMValueRef visitVariableAssignment(ViryaParser.VariableAssignmentContext ctx) {
        LLVMValueRef pointer = variables.get(ctx.IDENTIFIER().getText());
        LLVMValueRef value = visit(ctx.expression());

        LLVMBuildStore(builder, value, pointer);

        return pointer;
    }

    @Override
    public LLVMValueRef visitExpression(ViryaParser.ExpressionContext ctx) {
        return visit(ctx.equalityExpression());
    }

    @Override
    public LLVMValueRef visitEqualityExpression(ViryaParser.EqualityExpressionContext ctx) {
        LLVMValueRef result = visit(ctx.additiveExpression(0));

        for (int i = 1; i < ctx.additiveExpression().size(); i++) {
            LLVMValueRef right = visit(ctx.additiveExpression(i));

            String operator = ctx.getChild(2 * i - 1).getText();

            int predicate = switch (operator) {
                case "==" -> LLVMIntEQ;
                case "!=" -> LLVMIntNE;
                case ">"  -> LLVMIntSGT;
                case "<"  -> LLVMIntSLT;
                case ">=" -> LLVMIntSGE;
                case "<=" -> LLVMIntSLE;
                default -> throw new IllegalStateException(
                        "Unknown comparison operator: " + operator
                );
            };

            result = LLVMBuildICmp(builder, predicate, result, right, "comptmp");
        }

        return result;
    }

    @Override
    public LLVMValueRef visitAdditiveExpression(ViryaParser.AdditiveExpressionContext ctx) {

        LLVMValueRef result = visit(ctx.multiplicativeExpression(0));

        for (int i = 1; i < ctx.multiplicativeExpression().size(); i++) {
            LLVMValueRef right = visit(ctx.multiplicativeExpression(i));

            String operator = ctx.getChild(2 * i - 1).getText();

            LLVMValueRef value;

            if (operator.equals("+")) {
                value = LLVMBuildAdd(builder, result, right, "addtmp");
            } else {
                value = LLVMBuildSub(builder, result, right, "subtmp");
            }

            result = value;
        }

        return result;
    }

    @Override
    public LLVMValueRef visitMultiplicativeExpression(ViryaParser.MultiplicativeExpressionContext ctx) {
        LLVMValueRef result = visit(ctx.primitiveExpression(0));

        for (int i = 1; i < ctx.primitiveExpression().size(); i++) {
            LLVMValueRef right = visit(ctx.primitiveExpression(i));

            String operator = ctx.getChild(2 * i - 1).getText();

            LLVMValueRef value;

            if (operator.equals("*")) {
                value = LLVMBuildMul(builder, result, right, "multmp");
            } else {
                value = LLVMBuildSDiv(builder, result, right, "divtmp");
            }

            result = value;
        }

        return result;
    }

    @Override
    public LLVMValueRef visitIntegerExpression(ViryaParser.IntegerExpressionContext ctx) {
        LLVMTypeRef intType = LLVMInt32TypeInContext(context);
        long number = Long.parseLong(ctx.INTEGER_VAL().getText());

        return LLVMConstInt(intType, number, 1);
    }

    @Override
    public LLVMValueRef visitBoolExpression(ViryaParser.BoolExpressionContext ctx) {
        LLVMTypeRef boolType = LLVMInt1TypeInContext(context);

        if (ctx.BOOL_VAL().getText().equals("TRUE")) {
            return LLVMConstInt(boolType, 1, 0);
        } else {
            return LLVMConstInt(boolType, 0, 0);
        }
    }

    @Override
    public LLVMValueRef visitVariableExpression(ViryaParser.VariableExpressionContext ctx) {
        String id = ctx.IDENTIFIER().getText();

        LLVMValueRef pointer = variables.get(id);

        return LLVMBuildLoad2(builder, LLVMGetAllocatedType(variables.get(id)), pointer, id);
    }

    @Override
    public LLVMValueRef visitFunctionExpression(ViryaParser.FunctionExpressionContext ctx) {
        FunctionSymbol f = functions.get(ctx.IDENTIFIER().getText());

        LLVMValueRef function = LLVMGetNamedFunction(module, f.name());
        LLVMTypeRef functionType = LLVMGlobalGetValueType(function);

        PointerPointer<LLVMValueRef> arguments = new PointerPointer<>(f.parameterTypes().size());

        for (int i = 0; i < f.parameterTypes().size(); i++) {
            LLVMValueRef argument = visit(ctx.arguments().expression(i));

            arguments.put(i, argument);
        }

        return LLVMBuildCall2(
                builder,
                functionType,
                function,
                arguments,
                f.parameterTypes().size(),
                "calltmp"
        );
    }

    @Override
    public LLVMValueRef visitPrint(ViryaParser.PrintContext ctx) {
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
