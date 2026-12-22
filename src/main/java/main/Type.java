package main;

import org.bytedeco.llvm.LLVM.LLVMTypeRef;

import java.util.HashMap;
import java.util.Map;

public class Type {

    private static int ID = 0;
    private static Map<String, Type> types = new HashMap<>();

    private final String name;
    private final int id;
    private LLVMTypeRef storageType;
    private LLVMTypeRef structureType;

    public Type(String name, LLVMTypeRef structureType, LLVMTypeRef storageType) {
        this.name = name;
        this.storageType = storageType;
        this.structureType = structureType;
        this.id = ID++;
        types.put(name, this);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj.getClass() == Type.class) {
            return ((Type) obj).id == this.id;
        }
        return false;
    }

    public String getName() {
        return name;
    }

    public int getId() {
        return id;
    }

    public LLVMTypeRef getStorageType() {
        return storageType;
    }

    public LLVMTypeRef getStructureType() {
        return structureType;
    }

    public static Type valueOf(String name) {
        return types.get(name);
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
