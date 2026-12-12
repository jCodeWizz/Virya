package main;

import java.util.List;

public record FunctionSymbol(
        String name,
        Type returnType,
        List<String> parameterIds,
        List<Type> parameterTypes
) {}