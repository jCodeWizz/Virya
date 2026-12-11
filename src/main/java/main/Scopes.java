package main;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

public class Scopes {

    private final Deque<Map<String, Type>> scopes = new ArrayDeque<>();

    public void open() {
        scopes.add(new HashMap<>());
    }

    public void close() {
        System.out.println(scopes.pop());
    }

    public void addVariable(String id, Type type) {
        Map<String, Type> currentScope = scopes.peek();

        if (currentScope.containsKey(id)) {
            throw new RuntimeException("Variable already declared: " + id);
        }

        currentScope.put(id, type);
    }

    public Type getVariable(String id) {
        for (Map<String, Type> scope : scopes) {
            if (scope.containsKey(id)) {
                return scope.get(id);
            }
        }

        throw new RuntimeException("Variable " + id + " not found");
    }
}
