package visitors;

import exceptions.TypeException;
import main.*;
import virya.grammar.ViryaParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.bytedeco.llvm.global.LLVM.*;

public class TypeVisitor extends virya.grammar.ViryaParserBaseVisitor<Type> {

    private final Scopes<Type> scopes = new Scopes<>();
    private final Compile c;

    public TypeVisitor(Compile compile) {
        this.c = compile;

        new Type("int", LLVMInt32TypeInContext(c.context()), LLVMInt32TypeInContext(c.context()));
        new Type("bool", LLVMInt1TypeInContext(c.context()), LLVMInt1TypeInContext(c.context()));
        new Type("float", LLVMFloatTypeInContext(c.context()), LLVMFloatTypeInContext(c.context()));
    }

    @Override
    public Type visitFile(ViryaParser.FileContext ctx) {
        for (ViryaParser.ClassDeclarationContext classDeclaration : ctx.classDeclaration()) {
            ClassSymbol symbol = registerClass(classDeclaration);
            c.classSymbols().put(symbol.name(), symbol);
        }

        for (ViryaParser.FunctionDeclarationContext function : ctx.functionDeclaration()) {
            FunctionSymbol symbol = registerFunction(function);
            c.functionSymbols().put(symbol.name(), symbol);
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
                    throw new TypeException(left, "number comparison");
                }
            }

            if (left != right) { throw new TypeException(left, right); }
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

        if (expression != type) { throw new TypeException(expression, type); }

        scopes.put(ctx.IDENTIFIER().getText(), visitType(ctx.type()));

        return null;
    }

    @Override
    public Type visitVariableAssignment(ViryaParser.VariableAssignmentContext ctx) {

        Type expression = visit(ctx.expression());
        Type variable = visitPointer(ctx.pointer());

        if (variable != expression) { throw new TypeException(expression, variable); }

        return null;
    }

    @Override
    public Type visitType(ViryaParser.TypeContext ctx) {
        if (ctx.IDENTIFIER() != null) {
            String clazz = ctx.IDENTIFIER().getText();

            if (c.classSymbols().containsKey(clazz)) {
                return c.classSymbols().get(clazz).type();
            }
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

        FunctionSymbol f = c.functionSymbols().get(ctx.IDENTIFIER().getText());

        if (ctx.arguments() != null) {
            for (int i = 0; i < ctx.arguments().expression().size(); i++) {
                Type type = visit(ctx.arguments().expression(i));
                Type expected = f.parameterTypes().get(i);

                if (type != expected) { throw new TypeException(type, expected); }
            }
        }

        return c.functionSymbols().get(ctx.IDENTIFIER().getText()).returnType();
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
    public Type visitPointer(ViryaParser.PointerContext ctx) {
        if (ctx.FROM() == null) {
            return scopes.get(ctx.IDENTIFIER(0).getText());
        } else {

            System.out.println("Symbols: " + c.classSymbols());
            System.out.println(ctx.IDENTIFIER(0).getText());

            Type t = scopes.get(ctx.IDENTIFIER(0).getText());

            ClassSymbol s = c.classSymbols().get(t.getName());
            FieldSymbol f = s.fields().get(ctx.IDENTIFIER(1).getText());
            return f.type();
        }
    }

    private ClassSymbol registerClass(ViryaParser.ClassDeclarationContext ctx) {
        Map<String, FunctionSymbol> functions = new HashMap<>();
        Map<String, FieldSymbol> fields = new HashMap<>();
        String name = ctx.IDENTIFIER().getText();
        ClassSymbol classSymbol = new ClassSymbol(name, new Type(name, LLVMStructCreateNamed(c.context(), name), LLVMPointerType(LLVMInt8TypeInContext(c.context()), 0)), fields, functions);

        for (ViryaParser.FunctionDeclarationContext function : ctx.functionDeclaration()) {
            FunctionSymbol f = registerFunction(function);
            functions.put(f.name(), f);
        }

        int index = 0;
        for (ViryaParser.VariableDeclarationContext variableDeclaration : ctx.variableDeclaration()) {
            FieldSymbol s = registerField(variableDeclaration, index);
            fields.put(s.name(), s);
            index++;
        }

        return classSymbol;
    }

    private FieldSymbol registerField(ViryaParser.VariableDeclarationContext ctx, int index) {
        return new FieldSymbol(ctx.IDENTIFIER().getText(), visitType(ctx.type()), index, ctx.expression());
    }

    private FunctionSymbol registerFunction(ViryaParser.FunctionDeclarationContext ctx) {

        String name = ctx.IDENTIFIER().getText();
        Type returnType = visitType(ctx.type());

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
                parameters
        );

        if (c.functionSymbols().containsKey(name)) {
            throw new RuntimeException("Duplicate function: " + name);
        }

        return symbol;
    }
}
