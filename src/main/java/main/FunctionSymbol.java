package main;

import java.util.List;

public record FunctionSymbol(
        String name,
        Type returnType,
        List<String> parameterIds,
        List<Type> parameterTypes,
        ClassSymbol definedIn
) {

    @Override
    public String toString() {
        return "FunctionSymbol{" +
                "name='" + name + '\'' +
                ", returnType=" + returnType +
                ", parameterIds=" + parameterIds +
                ", parameterTypes=" + parameterTypes +
                ", definedIn=" +
                '}';
    }
}