package main;

import java.util.Map;

public record ClassSymbol(
        String name,
        Type type,
        Map<String, FieldSymbol> fields,
        Map<String, FunctionSymbol> methods
) {}
