package visitors;

import exceptions.TypeException;
import main.FunctionSymbol;
import main.Scopes;
import main.Type;
import virya.grammar.ViryaParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TypeVisitor extends virya.grammar.ViryaParserBaseVisitor<Type> {

    private final Scopes<Type> scopes = new Scopes<>();
    private final Map<String, FunctionSymbol> functionSymbols = new HashMap<>();

    @Override
    public Type visitFile(ViryaParser.FileContext ctx) {
        for (ViryaParser.FunctionDeclarationContext function : ctx.functionDeclaration()) {
            registerFunction(function);
        }

        System.out.println(functionSymbols);

        for (ViryaParser.FunctionDeclarationContext function : ctx.functionDeclaration()) {
            visit(function);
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
                if (left != Type.INT || right != Type.INT) {
                    throw new TypeException(left, "number comparison");
                }
            }

            if (left != right) { throw new TypeException(left, right); }
        }

        return ctx.additiveExpression().size() > 1 ? Type.BOOL : left;
    }

    @Override
    public Type visitAdditiveExpression(ViryaParser.AdditiveExpressionContext ctx) {
        Type left = visit(ctx.multiplicativeExpression(0));

        for (int i = 1; i < ctx.multiplicativeExpression().size(); i++) {
            Type right = visit(ctx.multiplicativeExpression(i));

            if (left != Type.INT && left != Type.FLOAT) { throw new TypeException(left, "additive"); }
            if (left != right) { throw new TypeException(left, right); }
        }

        return left;
    }

    @Override
    public Type visitMultiplicativeExpression(ViryaParser.MultiplicativeExpressionContext ctx) {
        Type left = visit(ctx.primitiveExpression(0));

        for (int i = 1; i < ctx.primitiveExpression().size(); i++) {
            Type right = visit(ctx.primitiveExpression(i));

            if (left != Type.INT && left != Type.FLOAT) { throw new TypeException(left, "multiplicative"); }
            if (left != right) { throw new TypeException(left, right); }
        }

        return left;
    }

    @Override
    public Type visitIncrease(ViryaParser.IncreaseContext ctx) {

        Type expression = visit(ctx.expression());
        Type current = scopes.get(ctx.IDENTIFIER().getText());

        if (expression != current) { throw new TypeException(expression, current); }

        return current;
    }

    @Override
    public Type visitIncreaseOne(ViryaParser.IncreaseOneContext ctx) {
        return scopes.get(ctx.IDENTIFIER().getText());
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
        Type variable = scopes.get(ctx.IDENTIFIER().getText());

        if (variable != expression) { throw new TypeException(expression, variable); }

        return null;
    }

    @Override
    public Type visitType(ViryaParser.TypeContext ctx) {
        return Type.valueOf(ctx.getText().toUpperCase());
    }

    @Override
    public Type visitParExpression(ViryaParser.ParExpressionContext ctx) {
        return visit(ctx.expression());
    }

    @Override
    public Type visitVariableExpression(ViryaParser.VariableExpressionContext ctx) {
        return scopes.get(ctx.IDENTIFIER().getText());
    }

    @Override
    public Type visitFunctionExpression(ViryaParser.FunctionExpressionContext ctx) {

        FunctionSymbol f = functionSymbols.get(ctx.IDENTIFIER().getText());

        if (ctx.arguments() != null) {
            for (int i = 0; i < ctx.arguments().expression().size(); i++) {
                Type type = visit(ctx.arguments().expression(i));
                Type expected = f.parameterTypes().get(i);

                if (type != expected) { throw new TypeException(type, expected); }
            }
        }

        return functionSymbols.get(ctx.IDENTIFIER().getText()).returnType();
    }

    @Override
    public Type visitIntegerExpression(ViryaParser.IntegerExpressionContext ctx) {
        return Type.INT;
    }

    @Override
    public Type visitBoolExpression(ViryaParser.BoolExpressionContext ctx) {
        return Type.BOOL;
    }

    private void registerFunction(ViryaParser.FunctionDeclarationContext ctx) {

        String name = ctx.IDENTIFIER().getText();
        Type returnType = Type.valueOf(ctx.type().getText().toUpperCase());

        List<Type> parameters = new ArrayList<>();
        List<String> names = new ArrayList<>();

        if (ctx.parameters() != null) {
            for (var parameter : ctx.parameters().parameter()) {
                parameters.add(Type.valueOf(parameter.type().getText().toUpperCase()));
                names.add(parameter.IDENTIFIER().getText());
            }
        }

        FunctionSymbol symbol = new FunctionSymbol(
                name,
                returnType,
                names,
                parameters
        );

        if (functionSymbols.containsKey(name)) {
            throw new RuntimeException("Duplicate function: " + name);
        }

        functionSymbols.put(name, symbol);
    }

    public Map<String, FunctionSymbol> getFunctionSymbols() {
        return functionSymbols;
    }
}
