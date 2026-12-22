package typing;

import org.antlr.v4.runtime.tree.ParseTree;
import org.junit.Before;
import org.junit.Test;
import util.Utils;
import visitors.TypeVisitor;

public class FunctionTests {

    private TypeVisitor visitor;

    @Before
    public void setup() {
        visitor = new TypeVisitor(null);
    }

    @Test
    public void testFunction() {
        ParseTree tree = Utils.parseTreeDirect("function1");
        visitor.visit(tree);
    }

    @Test
    public void testFunctionWithParameters() {
        ParseTree tree = Utils.parseTreeDirect("function2");
        visitor.visit(tree);
    }
}
