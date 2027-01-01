package visitors;

import exceptions.TypeException;
import main.*;
import org.antlr.v4.runtime.ParserRuleContext;
import org.bytedeco.javacpp.PointerPointer;
import org.bytedeco.llvm.LLVM.LLVMTypeRef;
import virya.grammar.ViryaParser;

import java.util.ArrayList;
import java.util.List;

import static org.bytedeco.llvm.global.LLVM.*;

public class TypeVisitor extends virya.grammar.ViryaParserBaseVisitor<Type> {

    private final Scopes<Type> scopes = new Scopes<>();
    private final Compile c;

    private final LLVMTypeRef arrayType;
    private final LLVMTypeRef arrayPointerType;

    public TypeVisitor(Compile compile) {
        this.c = compile;

        arrayPointerType = LLVMPointerType(LLVMInt8TypeInContext(c.context()), 0);
        arrayType = LLVMStructCreateNamed(c.context(), "Array");

        PointerPointer<LLVMTypeRef> fields = new PointerPointer<>(2);
        fields.put(0, LLVMInt32TypeInContext(c.context()));
        fields.put(1, arrayPointerType);
        LLVMStructSetBody(arrayType, fields, 2, 0);

        new Type("null", null, null);
        new Type("void", LLVMVoidTypeInContext(c.context()), LLVMVoidTypeInContext(c.context()));
        new Type("int", LLVMInt32TypeInContext(c.context()), LLVMInt32TypeInContext(c.context()));
        new Type("bool", LLVMInt1TypeInContext(c.context()), LLVMInt1TypeInContext(c.context()));
        new Type("float", LLVMFloatTypeInContext(c.context()), LLVMFloatTypeInContext(c.context()));

        createRootObjectClass();
    }

    private void createRootObjectClass() {
        String name = "RootObject";
        Type t = new Type(name, LLVMStructCreateNamed(c.context(), name), LLVMPointerType(LLVMInt8TypeInContext(c.context()), 0));
        ClassSymbol clazz = new ClassSymbol(name, t);

        clazz.addField("referenceCount", new FieldSymbol("referenceCount", false, Type.valueOf("int"), 0, null, clazz));
        c.addClass(clazz);
        PointerPointer<LLVMTypeRef> fields = new PointerPointer<>(1);
        fields.put(0, Type.valueOf("int").getStorageType());




        LLVMStructSetBody(clazz.getType().getStructureType(), fields, 1, 0);
    }

    @Override
    public Type visitFile(ViryaParser.FileContext ctx) {
        for (ViryaParser.ClassDeclarationContext classDeclaration : ctx.classDeclaration()) {
            String name = classDeclaration.IDENTIFIER(0).getText();
            c.addClass(new ClassSymbol(name, new Type(name, LLVMStructCreateNamed(c.context(), name), LLVMPointerType(LLVMInt8TypeInContext(c.context()), 0))));
        }

        for (ViryaParser.ClassDeclarationContext classDeclaration : ctx.classDeclaration()) {
            registerClass(classDeclaration);
        }

        for (ViryaParser.FunctionDeclarationContext function : ctx.functionDeclaration()) {
            FunctionSymbol symbol = registerFunction(function, null);
            c.addFunction(symbol);
        }

        System.out.println(c.classSymbols());
        System.out.println(c.functionSymbols());

        for (ViryaParser.FunctionDeclarationContext function : ctx.functionDeclaration()) {
            visit(function);
        }

        for (ViryaParser.ClassDeclarationContext classDeclaration : ctx.classDeclaration()) {
            visit(classDeclaration);
        }

        return null;
    }

    @Override
    public Type visitScope(ViryaParser.ScopeContext ctx) {
        scopes.open();

        visitChildren(ctx);

        scopes.close();
        return null;
    }

    @Override
    public Type visitClassDeclaration(ViryaParser.ClassDeclarationContext ctx) {
        scopes.open();

        visitChildren(ctx);

        scopes.close();

        return null;
    }

    @Override
    public Type visitFunctionDeclaration(ViryaParser.FunctionDeclarationContext ctx) {

        scopes.open();

        if (ctx.getParent() instanceof ViryaParser.ClassDeclarationContext classCtx) {
            String className = classCtx.IDENTIFIER(0).getText();

            scopes.put("this", c.getClass(className).getType());
        }

        if (ctx.parameters() != null) {
            visit(ctx.parameters());
        }

        visit(ctx.scope());
        scopes.close();

        return null;
    }

    @Override
    public Type visitParameter(ViryaParser.ParameterContext ctx) {
        scopes.put(ctx.IDENTIFIER().getText(), visitType(ctx.type()));

        return null;
    }

    @Override
    public Type visitEqualityExpression(ViryaParser.EqualityExpressionContext ctx) {
        Type left = visit(ctx.additiveExpression(0));

        for (int i = 1; i < ctx.additiveExpression().size(); i++) {
            Type right = visit(ctx.additiveExpression(i));

            if (ctx.LARGER() != null || ctx.LARGER_EQUALS() != null || ctx.SMALLER() != null || ctx.SMALLER_EQUALS() != null) {
                if (left != Type.valueOf("int") || right != Type.valueOf("int")) {
                    //TODO: throw new TypeException(left, "number comparison");
                }
            }
            if (left != Type.valueOf("null") && right != Type.valueOf("null")) {
                if (left != right) { throw new TypeException(left, right); }
            }
        }

        return ctx.additiveExpression().size() > 1 ? Type.valueOf("bool") : left;
    }

    @Override
    public Type visitAdditiveExpression(ViryaParser.AdditiveExpressionContext ctx) {
        Type left = visit(ctx.multiplicativeExpression(0));

        for (int i = 1; i < ctx.multiplicativeExpression().size(); i++) {
            Type right = visit(ctx.multiplicativeExpression(i));

            if (left != Type.valueOf("int") && left != Type.valueOf("float")) { throw new TypeException(left, "additive"); }
            if (left != right) { throw new TypeException(left, right); }
        }

        return left;
    }

    @Override
    public Type visitMultiplicativeExpression(ViryaParser.MultiplicativeExpressionContext ctx) {
        Type left = visit(ctx.primitiveExpression(0));

        for (int i = 1; i < ctx.primitiveExpression().size(); i++) {
            Type right = visit(ctx.primitiveExpression(i));

            if (left != Type.valueOf("int") && left != Type.valueOf("float")) { throw new TypeException(left, "multiplicative"); }
            if (left != right) { throw new TypeException(left, right); }
        }

        return left;
    }

    @Override
    public Type visitIncrease(ViryaParser.IncreaseContext ctx) {

        Type expression = visit(ctx.expression());
        Type current = visitPointer(ctx.pointer());

        if (expression != current) { throw new TypeException(expression, current); }

        return current;
    }

    @Override
    public Type visitIncreaseOne(ViryaParser.IncreaseOneContext ctx) {
        return visitPointer(ctx.pointer());
    }

    @Override
    public Type visitVariableDeclaration(ViryaParser.VariableDeclarationContext ctx) {

        Type expression = visit(ctx.expression());
        Type type = visit(ctx.type());
        if (expression != type && !expression.equals(Type.valueOf("null"))) { throw new TypeException(expression, type); }

        scopes.put(ctx.IDENTIFIER().getText(), visitType(ctx.type()));

        return null;
    }

    @Override
    public Type visitVariableAssignment(ViryaParser.VariableAssignmentContext ctx) {

        Type expression = visit(ctx.expression());
        Type variable = visitPointer(ctx.pointer());

        if (variable != expression && !expression.equals(Type.valueOf("null"))) { throw new TypeException(expression, variable); }

        return null;
    }

    @Override
    public Type visitType(ViryaParser.TypeContext ctx) {

        if (ctx.type() != null) {
            Type type = visitType(ctx.type());
            return getArrayType(type);
        }

        if (ctx.IDENTIFIER() != null) {
            String clazz = ctx.IDENTIFIER().getText();

            return c.getClass(clazz).getType();
        }

        return Type.valueOf(ctx.getText());
    }

    @Override
    public Type visitParExpression(ViryaParser.ParExpressionContext ctx) {
        return visit(ctx.expression());
    }

    @Override
    public Type visitVariableExpression(ViryaParser.VariableExpressionContext ctx) {
        return visitPointer(ctx.pointer());
    }

    @Override
    public Type visitFunctionExpression(ViryaParser.FunctionExpressionContext ctx) {
        return visitFunctionCall(ctx.functionCall());
    }

    @Override
    public Type visitFunctionCall(ViryaParser.FunctionCallContext ctx) {

        FunctionSymbol function = resolveFunctionSymbol(ctx.functionPointer());

        int offset = ctx.functionPointer().FROM() != null ? 1 : 0;
        int actualCount = ctx.arguments() == null ? 0 : ctx.arguments().expression().size();

        for (int i = 0; i < actualCount; i++) {
            Type actual = visit(ctx.arguments().expression(i));
            Type expected = function.parameterTypes().get(i + offset);

            if (actual != expected) {
                throw new TypeException(actual, expected);
            }
        }

        return function.returnType();
    }

    @Override
    public Type visitFunctionPointer(ViryaParser.FunctionPointerContext ctx) {
        return resolveFunctionSymbol(ctx).returnType();
    }

    @Override
    public Type visitArrayExpression(ViryaParser.ArrayExpressionContext ctx) {
        Type type = visitType(ctx.type());

        Type sizeType = visitExpression(ctx.expression());
        if (sizeType != Type.valueOf("int")) {
            throw new TypeException(sizeType, Type.valueOf("int"));
        }

        return getArrayType(type);
    }

    @Override
    public Type visitObjectExpression(ViryaParser.ObjectExpressionContext ctx) {
        return Type.valueOf(ctx.IDENTIFIER().getText());
    }

    @Override
    public Type visitIntegerExpression(ViryaParser.IntegerExpressionContext ctx) {
        return Type.valueOf("int");
    }

    @Override
    public Type visitBoolExpression(ViryaParser.BoolExpressionContext ctx) {
        return Type.valueOf("bool");
    }

    @Override
    public Type visitNullExpression(ViryaParser.NullExpressionContext ctx) {
        return Type.valueOf("null");
    }

    @Override
    public Type visitPointer(ViryaParser.PointerContext ctx) {
        Type current = scopes.get(ctx.IDENTIFIER().getText());

        System.out.println("Class name: " + usedInClassName(ctx));

        for (ViryaParser.PointerSuffixContext suffix : ctx.pointerSuffix()) {
            if (suffix.FROM() != null) {
                ClassSymbol clazz = c.getClass(current.getName());
                FieldSymbol field = clazz.findField(suffix.IDENTIFIER().getText());

                current = field.type();
            } else {
                Type indexType = visit(suffix.expression());
                if (indexType != Type.valueOf("int")) {
                    throw new TypeException(indexType, Type.valueOf("int"));
                }

                current = current.getValueType();
            }
        }

        return current;
    }

    private FunctionSymbol resolveFunctionSymbol(ViryaParser.FunctionPointerContext ctx) {
        if (ctx.FROM() == null) {
            return c.getFunction(ctx.IDENTIFIER(0).getText());
        }

        Type receiverType = scopes.get(ctx.IDENTIFIER(0).getText());
        ClassSymbol clazz = c.getClass(receiverType.getName());

        return clazz.findFunction(ctx.IDENTIFIER(1).getText());
    }

    private Type getArrayType(Type valueType) {
        String name = valueType.getName() + "[]";

        Type type = Type.valueOf(name);

        if (type == null) {
            return new Type(name, arrayType, arrayPointerType, valueType);
        }

        return type;
    }

    private void registerClass(ViryaParser.ClassDeclarationContext ctx) {
        String name = ctx.IDENTIFIER(0).getText();
        ClassSymbol classSymbol = c.getClass(name);

        if (ctx.INHERIT() != null) {
            classSymbol.setParent(c.getClass(ctx.IDENTIFIER(1).getText()));
        } else {
            classSymbol.setParent(c.getClass("RootObject"));
        }

        for (ViryaParser.FunctionDeclarationContext function : ctx.functionDeclaration()) {
            FunctionSymbol f = registerFunction(function, classSymbol);
            f.parameterTypes().add(0, classSymbol.getType());
            f.parameterIds().add(0, "this");
            classSymbol.addMethod(f.name(), f);
        }

        int index = 0;
        for (ViryaParser.VariableDeclarationContext variableDeclaration : ctx.variableDeclaration()) {
            FieldSymbol s = registerField(classSymbol, variableDeclaration, index);
            classSymbol.addField(s.name(), s);
            index++;
        }

    }

    private FieldSymbol registerField(ClassSymbol clazz, ViryaParser.VariableDeclarationContext ctx, int index) {
        return new FieldSymbol(ctx.IDENTIFIER().getText(), ctx.PUBLIC() != null, visitType(ctx.type()), index, ctx.expression(), clazz);
    }

    private FunctionSymbol registerFunction(ViryaParser.FunctionDeclarationContext ctx, ClassSymbol clazz) {

        String name = ctx.IDENTIFIER().getText();
        Type returnType = ctx.VOID() == null ? visitType(ctx.type()) : Type.valueOf("void");

        List<Type> parameters = new ArrayList<>();
        List<String> names = new ArrayList<>();

        if (ctx.parameters() != null) {
            for (var parameter : ctx.parameters().parameter()) {
                parameters.add(visitType(parameter.type()));
                names.add(parameter.IDENTIFIER().getText());
            }
        }

        FunctionSymbol symbol = new FunctionSymbol(
                name,
                returnType,
                names,
                parameters,
                clazz
        );

        for (FunctionSymbol fs : c.functionSymbols()) {
            if (fs.name().equalsIgnoreCase(name)) {
                throw new RuntimeException("Duplicate function: " + name);
            }
        }

        return symbol;
    }

    private String usedInClassName(ViryaParser.PointerContext pointer) {
        ParserRuleContext parent = pointer.getParent();

        while (parent != null) {

            if (parent instanceof ViryaParser.ClassDeclarationContext) {
                return ((ViryaParser.ClassDeclarationContext) parent).IDENTIFIER(0).getText();
            }

            parent = parent.getParent();
        }

        return null;
    }
}
