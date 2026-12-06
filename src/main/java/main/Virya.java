package main;

import org.bytedeco.javacpp.Loader;
import org.bytedeco.llvm.global.LLVM;

public class Virya {

    public static void main(String[] args) {
        try {
            System.out.println(Loader.load(LLVM.class));
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }
}