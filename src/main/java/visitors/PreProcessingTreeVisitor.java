package visitors;

import antlr4.ViryaParser;
import antlr4.ViryaParserBaseVisitor;

public class PreProcessingTreeVisitor extends ViryaParserBaseVisitor<String> {

    @Override
    public String visitFile(ViryaParser.FileContext ctx) {
        System.out.println("---");
        System.out.println("Visiting program:");
        System.out.println(ctx.getText());
        System.out.println("---");

        return super.visitFile(ctx);
    }
}
