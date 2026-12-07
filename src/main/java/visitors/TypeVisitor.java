package visitors;

public class TypeVisitor extends virya.grammar.ViryaParserBaseVisitor<String> {

    @Override
    public String visitFile(virya.grammar.ViryaParser.FileContext ctx) {
        return super.visitFile(ctx);
    }
}
