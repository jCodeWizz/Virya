package main;

import java.util.*;

public class  Scopes<T> {

    private final Deque<Map<String, T>> scopes = new ArrayDeque<>();

    public Scopes() {
        open();
    }

    public void open() {
        scopes.push(new HashMap<>());
    }

    public void close() {
        if (scopes.size() <= 1) {
            throw new IllegalStateException("Cannot close global scope");
        }

        scopes.pop();
    }

    public void put(String name, T value) {
        Map<String, T> current = scopes.peek();

        if (current.containsKey(name)) {
            throw new IllegalStateException(
                    "Variable already declared in this scope: " + name
            );
        }

        current.put(name, value);
    }

    public T get(String name) {
        for (Map<String, T> scope : scopes) {
            if (scope.containsKey(name)) {
                return scope.get(name);
            }
        }

        throw new IllegalStateException("Unknown variable: " + name);
    }
}