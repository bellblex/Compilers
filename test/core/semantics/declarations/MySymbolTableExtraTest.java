package core.semantics.declarations;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class MySymbolTableExtraTest extends JmmTestEnv {
    private static final String BASE_PATH = "core/semantics/symboltable/";
    private static final String RESOURCES_LOCATION = "test";

    public MySymbolTableExtraTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    @Test
    public void factorialHasImportAndExpectedMethodInfo() {
        var st = symbolTable("Factorial.jmm", false).getSymbolTable();

        assertEquals("Expected one import", 1, st.getImports().size());
        assertTrue("Expected imported class io", st.getImportedFullyQualifiedName("io").isPresent());

        var methods = st.getMethods("computeFactorial");
        assertEquals("Expected one computeFactorial method", 1, methods.size());

        var method = methods.getFirst();
        assertEquals("Expected one parameter", 1, method.parameters().size());
        assertTrue("Expected local variable num_aux", method.getLocalVariable("num_aux").isPresent());
    }
}


