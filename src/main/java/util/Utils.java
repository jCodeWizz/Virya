package util;

import virya.grammar.ViryaLexer;
import virya.grammar.ViryaParser;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.ParseTree;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class Utils {

    public static ParseTree parseTree(String file) {
        try {
            String source = Files.readString(Path.of("programs/simple.vy"));
            ViryaLexer lexer = new ViryaLexer(CharStreams.fromString(source));
            CommonTokenStream tokens = new CommonTokenStream(lexer);
            ViryaParser parser = new ViryaParser(tokens);
            return parser.file();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static List<Integer> getTokens(String input) {
        CharStream charStream = CharStreams.fromString(input);
        ViryaLexer lexer = new ViryaLexer(charStream);

        return lexer.getAllTokens().stream()
                .map(Token::getType)
                .toList();
    }
}
