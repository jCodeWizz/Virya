package main;

import virya.grammar.ViryaParser;

public record FieldSymbol(
        String name,
        Type type,
        int index,
        ViryaParser.ExpressionContext expression,
        ClassSymbol declaredIn
) {


    @Override
    public String toString() {
        return "";
    }
}
