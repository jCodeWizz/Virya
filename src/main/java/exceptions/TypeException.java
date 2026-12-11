package exceptions;

import main.Type;

public class TypeException extends RuntimeException {
    public TypeException(Type a, Type b) {
        super("Type error: " + a + " -> " + b);
    }
}
