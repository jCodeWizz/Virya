package visitors;

import main.*;
import org.bytedeco.javacpp.PointerPointer;
import org.bytedeco.llvm.LLVM.*;
import virya.grammar.ViryaParser;
import virya.grammar.ViryaParserBaseVisitor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.bytedeco.llvm.global.LLVM.*;
import static org.bytedeco.llvm.global.LLVM.LLVMConstInt;

public class CodeGenVisitor extends ViryaParserBaseVisitor<LLVMValueRef> {

    private LLVMValueRef printfFunction;
    private LLVMTypeRef printfType;

    public Scopes<VariableSymbol> variables = new Scopes<>();
    private final Compile c;

    public CodeGenVisitor(Compile compile) {
        this.c = compile;

        generatePrintCode();
        generateClasses();
        generateFunctionHeaders();
    }

    private void generateClasses() {
        for (ClassSymbol classSymbol : c.classSymbols().values()) {
            List<FieldSymbol> fieldSymbols = classSymbol.getFields();
            PointerPointer<LLVMTypeRef> fields = new PointerPointer<>(fieldSymbols.size());
            int index = 0;
            for (FieldSymbol f : fieldSymbols) {
                fields.put(index, f.type().getStorageType());
                index++;
            }
            LLVMStructSetBody(classSymbol.getType().getStructureType(), fields, fieldSymbols.size(), 0);
        }
    }

    private void generateFunctionHeaders(FunctionSymbol f, String name) {
        PointerPointer<LLVMTypeRef> args = new PointerPointer<>(f.parameterTypes().size());
        for (int i = 0; i < f.parameterTypes().size(); i++) {
            args.put(i, f.parameterTypes().get(i).getStorageType());
        }

        LLVMTypeRef functionType = LLVMFunctionType(f.returnType().getStorageType(), args, f.parameterTypes().size(), 0);
        LLVMValueRef function = LLVMAddFunction(c.module(), name, functionType);
        LLVMBasicBlockRef entry = LLVMAppendBasicBlockInContext(c.context(), function, "entry");
        LLVMPositionBuilderAtEnd(c.builder(), entry);
    }

    private void generateFunctionHeaders() {
        for (FunctionSymbol f : c.functionSymbols().values()) {
            generateFunctionHeaders(f, f.name());
        }

        for (ClassSymbol classSymbol : c.classSymbols().values()) {
            for (FunctionSymbol functionSymbol : classSymbol.getMethods().values()) {
                generateFunctionHeaders(functionSymbol, classSymbol.getName() + "#" + functionSymbol.name());
            }
        }
    }

    private void generatePrintCode() {
        LLVMTypeRef intType = LLVMInt32TypeInContext(c.context());
        LLVMTypeRef charPointerType = LLVMPointerType(LLVMInt8TypeInContext(c.context()), 0);

        PointerPointer<LLVMTypeRef> printfArgs = new PointerPointer<>(1);
        printfArgs.put(0, charPointerType);

        printfType = LLVMFunctionType(intType, printfArgs, 1, 1);

        printfFunction = LLVMAddFunction(c.module(), "printf", printfType);
    }

    @Override
    public LLVMValueRef visitFile(ViryaParser.FileContext ctx) {
        visitChildren(ctx);

        return LLVMGetNamedFunction(c.module(), "main");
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
        FunctionSymbol f = resolveFunction(ctx);
        String fName = resolveFunctionName(ctx, f);

        LLVMValueRef function = LLVMGetNamedFunction(c.module(), fName);
        LLVMBasicBlockRef entry = LLVMGetEntryBasicBlock(function);
        LLVMPositionBuilderAtEnd(c.builder(), entry);

        variables.open();

        for (int i = 0; i < f.parameterIds().size(); i++) {

            String name = f.parameterIds().get(i);

            LLVMTypeRef type = f.parameterTypes().get(i).getStorageType();

            LLVMValueRef argument = LLVMGetParam(function, i);
            LLVMValueRef pointer = LLVMBuildAlloca(c.builder(), type, name);

            LLVMBuildStore(c.builder(), argument, pointer);

            variables.put(name, new VariableSymbol(f.parameterTypes().get(i), pointer));
        }

        visit(ctx.scope()); //TODO: last child always has to be a return statement?

        variables.close();

        return function;
    }

    @Override
    public LLVMValueRef visitReturn(ViryaParser.ReturnContext ctx) {
        if (ctx.expression() != null) {
            LLVMValueRef value = visit(ctx.expression());
            return LLVMBuildRet(c.builder(), value);
        }

        return LLVMBuildRetVoid(c.builder());
    }

    @Override
    public LLVMValueRef visitFor(ViryaParser.ForContext ctx) {

        LLVMValueRef function = LLVMGetBasicBlockParent(LLVMGetInsertBlock(c.builder()));
        visit(ctx.assignment());

        LLVMBasicBlockRef conditionBlock = LLVMAppendBasicBlockInContext(c.context(), function, "condition");
        LLVMBasicBlockRef forBlock = LLVMAppendBasicBlockInContext(c.context(), function, "for");
        LLVMBasicBlockRef assignmentBlock = LLVMAppendBasicBlockInContext(c.context(), function, "assignment");
        LLVMBasicBlockRef endBlock = LLVMAppendBasicBlockInContext(c.context(), function, "end");
        LLVMBuildBr(c.builder(), conditionBlock);

        LLVMPositionBuilderAtEnd(c.builder(), conditionBlock);
        LLVMValueRef result = visit(ctx.equalityExpression());
        LLVMBuildCondBr(c.builder(), result, forBlock, endBlock);

        LLVMPositionBuilderAtEnd(c.builder(), forBlock);
        visit(ctx.scope());
        LLVMBuildBr(c.builder(), assignmentBlock);

        LLVMPositionBuilderAtEnd(c.builder(), assignmentBlock);
        visit(ctx.variableAssignment());
        LLVMBuildBr(c.builder(), conditionBlock);

        LLVMPositionBuilderAtEnd(c.builder(), endBlock);

        return null;
    }

    @Override
    public LLVMValueRef visitWhile(ViryaParser.WhileContext ctx) {

        LLVMValueRef function = LLVMGetBasicBlockParent(LLVMGetInsertBlock(c.builder()));

        LLVMBasicBlockRef conditionBlock = LLVMAppendBasicBlockInContext(c.context(), function, "condition");
        LLVMBasicBlockRef whileBlock = LLVMAppendBasicBlockInContext(c.context(), function, "while");
        LLVMBasicBlockRef endBlock = LLVMAppendBasicBlockInContext(c.context(), function, "end");

        LLVMBuildBr(c.builder(), conditionBlock);

        LLVMPositionBuilderAtEnd(c.builder(), conditionBlock);
        LLVMValueRef result = visit(ctx.equalityExpression());
        LLVMBuildCondBr(c.builder(), result, whileBlock, endBlock);

        LLVMPositionBuilderAtEnd(c.builder(), whileBlock);
        visit(ctx.scope());
        if (LLVMGetBasicBlockTerminator(LLVMGetInsertBlock(c.builder())) == null) {
            LLVMBuildBr(c.builder(), conditionBlock);
        }

        LLVMPositionBuilderAtEnd(c.builder(), endBlock);

        return null;
    }

    @Override
    public LLVMValueRef visitIf(ViryaParser.IfContext ctx) {

        LLVMValueRef result = visit(ctx.equalityExpression());
        LLVMValueRef function = LLVMGetBasicBlockParent(LLVMGetInsertBlock(c.builder()));

        LLVMBasicBlockRef ifBlock = LLVMAppendBasicBlockInContext(c.context(), function, "if");
        LLVMBasicBlockRef elseBlock = LLVMAppendBasicBlockInContext(c.context(), function, "else");
        LLVMBasicBlockRef endBlock = LLVMAppendBasicBlockInContext(c.context(), function, "end");
        LLVMBuildCondBr(c.builder(), result, ifBlock, elseBlock);

        LLVMPositionBuilderAtEnd(c.builder(), ifBlock);
        visit(ctx.scope(0));

        if (LLVMGetBasicBlockTerminator(LLVMGetInsertBlock(c.builder())) == null) {
            LLVMBuildBr(c.builder(), endBlock);
        }

        LLVMPositionBuilderAtEnd(c.builder(), elseBlock);

        if (ctx.scope().size() > 1) {
            visit(ctx.scope(1));
        }

        if (LLVMGetBasicBlockTerminator(LLVMGetInsertBlock(c.builder())) == null) {
            LLVMBuildBr(c.builder(), endBlock);
        }

        LLVMPositionBuilderAtEnd(c.builder(), endBlock);
        return null;
    }

    @Override
    public LLVMValueRef visitClassDeclaration(ViryaParser.ClassDeclarationContext ctx) {
        for (ViryaParser.FunctionDeclarationContext method : ctx.functionDeclaration()) {
            visit(method);
        }


        return null;
    }

    @Override
    public LLVMValueRef visitVariableDeclaration(ViryaParser.VariableDeclarationContext ctx) {
        LLVMTypeRef type = Type.valueOf(ctx.type().getText()).getStorageType();

        LLVMValueRef value = visit(ctx.expression());
        LLVMValueRef pointer = LLVMBuildAlloca(c.builder(), type, ctx.IDENTIFIER().getText());
        LLVMBuildStore(c.builder(), value, pointer);

        variables.put(ctx.IDENTIFIER().getText(), new VariableSymbol(Type.valueOf(ctx.type().getText()), pointer));

        return pointer;
    }

    @Override
    public LLVMValueRef visitIncrease(ViryaParser.IncreaseContext ctx) {
        LLVMTypeRef intType = LLVMInt32TypeInContext(c.context());

        LLVMValueRef pointer = visitPointer(ctx.pointer());
        LLVMValueRef current = LLVMBuildLoad2(c.builder(), intType, pointer, "current");
        LLVMValueRef increase = visit(ctx.expression());

        LLVMValueRef newValue = LLVMBuildAdd(c.builder(), current, increase, "new");
        LLVMBuildStore(c.builder(), newValue, pointer);

        return null;
    }

    @Override
    public LLVMValueRef visitIncreaseOne(ViryaParser.IncreaseOneContext ctx) {
        LLVMTypeRef intType = LLVMInt32TypeInContext(c.context());

        LLVMValueRef pointer = visitPointer(ctx.pointer());
        LLVMValueRef current = LLVMBuildLoad2(c.builder(), intType, pointer, "current");
        LLVMValueRef increase = LLVMConstInt(intType, 1, 1);

        LLVMValueRef newValue = LLVMBuildAdd(c.builder(), current, increase, "new");
        LLVMBuildStore(c.builder(), newValue, pointer);

        return null;
    }

    @Override
    public LLVMValueRef visitVariableAssignment(ViryaParser.VariableAssignmentContext ctx) {
        LLVMValueRef pointer = visitPointer(ctx.pointer());
        LLVMValueRef value = visit(ctx.expression());

        LLVMBuildStore(c.builder(), value, pointer);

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
                case ">" -> LLVMIntSGT;
                case "<" -> LLVMIntSLT;
                case ">=" -> LLVMIntSGE;
                case "<=" -> LLVMIntSLE;
                default -> throw new IllegalStateException("Unknown comparison operator: " + operator);
            };

            result = LLVMBuildICmp(c.builder(), predicate, result, right, "comptmp");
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
                value = LLVMBuildAdd(c.builder(), result, right, "addtmp");
            } else {
                value = LLVMBuildSub(c.builder(), result, right, "subtmp");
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
                value = LLVMBuildMul(c.builder(), result, right, "multmp");
            } else {
                value = LLVMBuildSDiv(c.builder(), result, right, "divtmp");
            }

            result = value;
        }

        return result;
    }

    @Override
    public LLVMValueRef visitArrayExpression(ViryaParser.ArrayExpressionContext ctx) {
        Type type = Type.valueOf(ctx.type().getText());
        Type arrayType = Type.valueOf(type.getName() + "[]");

        LLVMTypeRef structureType = arrayType.getStructureType();
        LLVMValueRef array = LLVMBuildMalloc(c.builder(), structureType, "array");

        LLVMValueRef length = visit(ctx.expression());
        LLVMValueRef lengthPointer = LLVMBuildStructGEP2(c.builder(), structureType, array, 0, "array.length.ptr");
        LLVMBuildStore(c.builder(), length, lengthPointer);

        LLVMValueRef data = LLVMBuildArrayMalloc(c.builder(), type.getStorageType(), length, "array.data");
        LLVMValueRef dataPointer = LLVMBuildStructGEP2(c.builder(), structureType, array, 1, "array.data.ptr");

        LLVMBuildStore(c.builder(), data, dataPointer);

        return array;
    }

    @Override
    public LLVMValueRef visitIntegerExpression(ViryaParser.IntegerExpressionContext ctx) {
        LLVMTypeRef intType = LLVMInt32TypeInContext(c.context());
        long number = Long.parseLong(ctx.INTEGER_VAL().getText());

        return LLVMConstInt(intType, number, 1);
    }

    @Override
    public LLVMValueRef visitBoolExpression(ViryaParser.BoolExpressionContext ctx) {
        LLVMTypeRef boolType = LLVMInt1TypeInContext(c.context());

        if (ctx.BOOL_VAL().getText().equals("TRUE")) {
            return LLVMConstInt(boolType, 1, 0);
        } else {
            return LLVMConstInt(boolType, 0, 0);
        }
    }

    @Override
    public LLVMValueRef visitVariableExpression(ViryaParser.VariableExpressionContext ctx) {
        LLVMValueRef pointer = visitPointer(ctx.pointer());
        Type type = resolvePointerType(ctx.pointer());

        return LLVMBuildLoad2(c.builder(), type.getStorageType(), pointer, ctx.getText());
    }

    @Override
    public LLVMValueRef visitNullExpression(ViryaParser.NullExpressionContext ctx) {
        return LLVMConstNull(LLVMPointerType(LLVMInt8TypeInContext(c.context()), 0));
    }

    @Override
    public LLVMValueRef visitFunctionPointer(ViryaParser.FunctionPointerContext ctx) {

        if (ctx.FROM() == null) {
            FunctionSymbol f = c.functionSymbols().get(ctx.IDENTIFIER(0).getText());
            return LLVMGetNamedFunction(c.module(), f.name());
        }

        ClassSymbol clazz = c.classSymbols().get(variables.get(ctx.IDENTIFIER(0).getText()).type().getName());
        FunctionSymbol f = clazz.findFunction(ctx.IDENTIFIER(1).getText());
        return LLVMGetNamedFunction(c.module(), f.definedIn().getName() + "#" + f.name());

    }

    @Override
    public LLVMValueRef visitFunctionCall(ViryaParser.FunctionCallContext ctx) {
        LLVMValueRef function = visitFunctionPointer(ctx.functionPointer());
        LLVMTypeRef functionType = LLVMGlobalGetValueType(function);

        boolean isMethod = ctx.functionPointer().FROM() != null;
        int offset = isMethod ? 1 : 0;
        int argumentSize = ctx.arguments() == null ? 0 : ctx.arguments().expression().size();
        PointerPointer<LLVMValueRef> arguments = new PointerPointer<>(argumentSize + offset);

        if (isMethod) {
            arguments.put(0, getMethodReceiver(ctx.functionPointer()));
        }

        for (int i = 0; i < argumentSize; i++) {
            LLVMValueRef argument = visit(ctx.arguments().expression(i));
            arguments.put(i + offset, argument);
        }

        return LLVMBuildCall2(c.builder(), functionType, function, arguments, argumentSize + offset, functionType.equals(Type.valueOf("void").getStorageType()) ? "" : "calltmp");
    }

    @Override
    public LLVMValueRef visitFunctionExpression(ViryaParser.FunctionExpressionContext ctx) {
        return visitFunctionCall(ctx.functionCall());
    }

    @Override
    public LLVMValueRef visitObjectExpression(ViryaParser.ObjectExpressionContext ctx) {
        ClassSymbol s = c.classSymbols().get(ctx.IDENTIFIER().getText());
        LLVMTypeRef type = s.getType().getStructureType();
        LLVMValueRef ref = LLVMBuildMalloc(c.builder(), type, s.getName());

        for (FieldSymbol f : s.getFields()) {
            LLVMValueRef value;

            if (f.expression() == null) {
                value = LLVMConstInt(Type.valueOf("int").getStorageType(), 0, 1);
            } else {
                value = visitExpression(f.expression());
            }

            LLVMValueRef pointer = LLVMBuildStructGEP2(c.builder(), s.getType().getStructureType(), ref, s.findIndex(f), f.name() + ".ptr");
            LLVMBuildStore(c.builder(), value, pointer);
        }

        return ref;
    }

    @Override
    public LLVMValueRef visitPointer(ViryaParser.PointerContext ctx) {

        VariableSymbol variable = variables.get(ctx.IDENTIFIER().getText());
        LLVMValueRef address = variable.pointer();
        Type currentType = variable.type();

        for (ViryaParser.PointerSuffixContext suffix : ctx.pointerSuffix()) {
            if (suffix.FROM() != null) {
                ClassSymbol clazz = c.classSymbols().get(currentType.getName());

                FieldSymbol field = clazz.findField(suffix.IDENTIFIER().getText());
                LLVMValueRef object = LLVMBuildLoad2(c.builder(), currentType.getStorageType(), address, "object");

                address = LLVMBuildStructGEP2(c.builder(), clazz.getType().getStructureType(), object, clazz.findIndex(field), field.name() + ".ptr");
                currentType = field.type();
            } else {
                LLVMValueRef array = LLVMBuildLoad2(c.builder(), currentType.getStorageType(), address, "array");
                LLVMTypeRef descriptorType = currentType.getStructureType();

                //TODO: LLVMValueRef lengthPointer = LLVMBuildStructGEP2(c.builder(), descriptorType, array, 0, "array.length.ptr");
                //TODO: LLVMValueRef length = LLVMBuildLoad2(c.builder(), LLVMInt32TypeInContext(c.context()), lengthPointer, "array.length");

                LLVMValueRef dataPointer = LLVMBuildStructGEP2(c.builder(), descriptorType, array, 1, "array.data.ptr");
                LLVMValueRef data = LLVMBuildLoad2(c.builder(), currentType.getStorageType(), dataPointer, "array.data");

                LLVMValueRef index = visit(suffix.expression());
                //TODO: checkArrayBounds(index, length);

                PointerPointer<LLVMValueRef> indices = new PointerPointer<>(1);
                indices.put(0, index);

                Type elementType = currentType.getValueType();
                address = LLVMBuildGEP2(c.builder(), elementType.getStorageType(), data, indices, 1, "array.element.ptr");
                currentType = elementType;
            }
        }

        return address;
    }

    @Override
    public LLVMValueRef visitPrint(ViryaParser.PrintContext ctx) {
        LLVMValueRef value = visit(ctx.expression());
        LLVMValueRef format = LLVMBuildGlobalStringPtr(c.builder(), "%d\n", ".format");

        PointerPointer<LLVMValueRef> args = new PointerPointer<>(2);
        args.put(0, format);
        args.put(1, value);

        return LLVMBuildCall2(c.builder(), printfType, printfFunction, args, 2, "");
    }

    private FunctionSymbol resolveFunction(ViryaParser.FunctionDeclarationContext ctx) {
        String name = ctx.IDENTIFIER().getText();

        if (ctx.getParent() instanceof ViryaParser.ClassDeclarationContext classCtx) {
            ClassSymbol clazz = c.classSymbols().get(classCtx.IDENTIFIER(0).getText());

            return clazz.findFunction(name);
        }

        return c.functionSymbols().get(name);
    }

    private String resolveFunctionName(ViryaParser.FunctionDeclarationContext ctx, FunctionSymbol f) {
        if (ctx.getParent() instanceof ViryaParser.ClassDeclarationContext classCtx) {
            ClassSymbol clazz = c.classSymbols().get(classCtx.IDENTIFIER(0).getText());

            return clazz.getName() + "#" + f.name();
        }

        return f.name();
    }

    private LLVMValueRef getMethodReceiver(ViryaParser.FunctionPointerContext ctx) {
        VariableSymbol receiver = variables.get(ctx.IDENTIFIER(0).getText());

        return LLVMBuildLoad2(c.builder(), receiver.type().getStorageType(), receiver.pointer(), "this");
    }

    private Type resolvePointerType(ViryaParser.PointerContext ctx) {
        Type current = variables.get(ctx.IDENTIFIER().getText()).type();

        for (ViryaParser.PointerSuffixContext suffix : ctx.pointerSuffix()) {
            if (suffix.FROM() != null) {
                ClassSymbol clazz = c.classSymbols().get(current.getName());
                FieldSymbol field = clazz.findField(suffix.IDENTIFIER().getText());

                current = field.type();
            } else {
                current = current.getValueType();
            }
        }

        return current;
    }
}
