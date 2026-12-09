package visitors;

import main.Type;
import virya.grammar.ViryaParser;

public class TypeVisitor extends virya.grammar.ViryaParserBaseVisitor<Type> {

    @Override
    public Type visitFile(virya.grammar.ViryaParser.FileContext ctx) {
        return super.visitFile(ctx);
    }

    @Override
    public Type visitStatement(ViryaParser.StatementContext ctx) {
        return super.visitStatement(ctx);
    }

    @Override
    public Type visitFunctionDeclaration(ViryaParser.FunctionDeclarationContext ctx) {
        return super.visitFunctionDeclaration(ctx);
    }

    @Override
    public Type visitAddExpression(ViryaParser.AddExpressionContext ctx) {
        Type a = visit(ctx.expression(0));
        Type b = visit(ctx.expression(1));

        if (a != b) {
            throw new RuntimeException("Types are not equal: " + a + " : " + b);
        }

        return a;
    }

    @Override
    public Type visitIntegerExpression(ViryaParser.IntegerExpressionContext ctx) {
        return Type.INT;
    }
}
