package exceptions;

import main.Type;

public class TypeException extends RuntimeException {
    public TypeException(Type a, Type b) {
        super("Type error: " + a + " -> " + b);
    }

    public TypeException(Type a, String operation) {
        super("Type error: " + a + " does not support " + operation);
    }
}
