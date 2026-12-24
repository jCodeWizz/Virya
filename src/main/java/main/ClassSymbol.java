package main;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ClassSymbol {

    private final String name;
    private final Type type;
    private final Map<String, FieldSymbol> fields;
    private final Map<String, FunctionSymbol> methods;
    private ClassSymbol parent;

    public ClassSymbol(String name, Type type) {
        this.name = name;
        this.type = type;
        this.fields = new HashMap<>();
        this.methods = new HashMap<>();
        this.parent = null;
    }

    public Type getType() {
        return type;
    }

    public void setParent(ClassSymbol parent) {
        this.parent = parent;
    }

    public ClassSymbol getParent() {
        return parent;
    }

    public String getName() {
        return name;
    }

    public void addField(String name, FieldSymbol field) {
        fields.put(name, field);
    }

    public void addMethod(String name, FunctionSymbol function) {
        methods.put(name, function);
    }

    public int findIndex(FieldSymbol field) {
        if (field.declaredIn() == this) {
            return field.index();
        }

        if (parent != null) {
            return fields.size() + parent.findIndex(field);
        }
        return -1;
    }

    public List<FieldSymbol> getFields() {
        List<FieldSymbol> result = new ArrayList<>(fields.values());

        if (parent != null) {
            result.addAll(parent.getFields());
        }

        return result;
    }

    public FunctionSymbol findFunction(String name) {
        if (methods.containsKey(name)) {
            return methods.get(name);
        }

        if (parent != null) {
            return parent.findFunction(name);
        }

        return null;
    }

    public FieldSymbol findField(String name) {
        if (fields.containsKey(name)) {
            return fields.get(name);
        }

        if (parent != null) {
            return parent.findField(name);
        }

        return null;
    }

    @Override
    public String toString() {
        return "ClassSymbol{" +
                "name='" + name + '\'' +
                ", type=" + type +
                ", fields=" + fields +
                ", methods=" + methods +
                ", parent=" + parent +
                '}';
    }
}
