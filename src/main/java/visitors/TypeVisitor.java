package visitors;

import exceptions.TypeException;
import main.FunctionSymbol;
import main.Scopes;
import main.Type;
import virya.grammar.ViryaParser;

import java.util.*;

public class TypeVisitor extends virya.grammar.ViryaParserBaseVisitor<Type> {

    private final Scopes scopes = new Scopes();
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
    public Type visitVariableDeclaration(ViryaParser.VariableDeclarationContext ctx) {

        Type expression = visit(ctx.expression());
        Type type = visit(ctx.type());

        if (expression != type) { throw new TypeException(expression, type); }

        scopes.addVariable(ctx.IDENTIFIER().getText(), type);

        return type;
    }

    @Override
    public Type visitType(ViryaParser.TypeContext ctx) {
        return Type.valueOf(ctx.getText().toUpperCase());
    }

    @Override
    public Type visitFunctionExpression(ViryaParser.FunctionExpressionContext ctx) {
        return functionSymbols.get(ctx.IDENTIFIER().getText()).returnType();
    }

    @Override
    public Type visitAddExpression(ViryaParser.AddExpressionContext ctx) {
        Type a = visit(ctx.expression(0));
        Type b = visit(ctx.expression(1));

        if (a != b) {
            throw new TypeException(a, b);
        }

        return a;
    }

    @Override
    public Type visitVariableAssignment(ViryaParser.VariableAssignmentContext ctx) {

        Type expression = visit(ctx.expression());
        Type variable = scopes.getVariable(ctx.IDENTIFIER().getText());

        if (variable != expression) { throw new TypeException(expression, variable); }

        return null;
    }

    @Override
    public Type visitVariableExpression(ViryaParser.VariableExpressionContext ctx) {
        return scopes.getVariable(ctx.IDENTIFIER().getText());
    }

    private void registerFunction(ViryaParser.FunctionDeclarationContext ctx) {

        String name = ctx.IDENTIFIER().getText();
        Type returnType = Type.valueOf(ctx.type().getText().toUpperCase());

        List<Type> parameters = new ArrayList<>();

        if (ctx.parameters() != null) {
            for (var parameter : ctx.parameters().parameter()) {
                parameters.add(Type.valueOf(parameter.type().getText()));
            }
        }

        FunctionSymbol symbol = new FunctionSymbol(
                name,
                returnType,
                parameters
        );

        if (functionSymbols.containsKey(name)) {
            throw new RuntimeException("Duplicate function: " + name);
        }

        functionSymbols.put(name, symbol);
    }

    @Override
    public Type visitIntegerExpression(ViryaParser.IntegerExpressionContext ctx) {
        return Type.INT;
    }

    public Scopes getScopes() {
        return scopes;
    }

    public Map<String, FunctionSymbol> getFunctionSymbols() {
        return functionSymbols;
    }
}
