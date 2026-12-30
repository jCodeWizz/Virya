package main;

import virya.grammar.ViryaParser;

public record FieldSymbol(
        String name,
        boolean isPublic,
        Type type,
        int index,
        ViryaParser.ExpressionContext expression,
        ClassSymbol declaredIn
) {

    @Override
    public String toString() {
        return "FieldSymbol{" +
                "name='" + name + '\'' +
                ", isPublic=" + isPublic +
                ", type=" + type +
                ", index=" + index +
                ", expression=" + expression +
                ", declaredIn=" +
                '}';
    }
}
