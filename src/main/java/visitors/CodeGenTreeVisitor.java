package visitors;

import antlr4.ViryaParser;
import antlr4.ViryaParserBaseVisitor;

public class CodeGenTreeVisitor extends ViryaParserBaseVisitor<String> {

    @Override
    public String visitFile(ViryaParser.FileContext ctx) {
        System.out.println("--- CODE GENERATION ---");
        System.out.println("Visiting program:");
        System.out.println(ctx.getText());
        System.out.println("-----------------------");

        return super.visitFile(ctx);
    }

    @Override
    public String visitAssignment(ViryaParser.AssignmentContext ctx) {

        if (ctx.INT() != null) {
            String id = ctx.IDENTIFIER().getText();
            int value = Integer.parseInt(visitExpression(ctx.expression()));

        } else {

        }



        return super.visitAssignment(ctx);
    }
}
