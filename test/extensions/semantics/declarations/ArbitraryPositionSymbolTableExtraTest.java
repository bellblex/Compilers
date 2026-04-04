package extensions.semantics.declarations;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import java.util.List;

public class ArbitraryPositionSymbolTableExtraTest extends JmmTestEnv {

    public ArbitraryPositionSymbolTableExtraTest() {
        super("", "");
    }

    @Test
    public void testFieldMethodMethodField() {
        setDescription("Fields and methods should be added to the symbol table even when fields appear before and after methods");
        var semantics = symbolTableFromSnippet("""
                package x;
                class FieldMethodMethodField {
                    int field1;
                    public void method1() {}
                    public void method2() {}
                    boolean field2;
                }
                """, false);

        var fields = semantics.getSymbolTable().getFields();
        assertEquals("Number of fields should be 2", 2, fields.size());
        assertEquals("First field name should be field1", "field1", fields.getFirst().name());
        assertEquals("Second field name should be field2", "field2", fields.get(1).name());

        var expectedMethods = List.of("method1", "method2");
        var methods = semantics.getSymbolTable().getMethods().stream()
                .filter(m -> expectedMethods.contains(m.name()))
                .toList();

        assertEquals("Number of methods should be 2", 2, methods.size());
        assertEquals("First method name should be method1", "method1", methods.getFirst().name());
        assertEquals("Second method name should be method2", "method2", methods.get(1).name());
    }

    @Test
    public void testFieldMethodFieldMethod() {
        setDescription("Interleaved fields and methods should be added to the symbol table in declaration order");
        var semantics = symbolTableFromSnippet("""
                package x;
                class FieldMethodFieldMethod {
                    int field1;
                    public void method1() {}
                    boolean field2;
                    public void method2() {}
                }
                """, false);

        var fields = semantics.getSymbolTable().getFields();
        assertEquals("Number of fields should be 2", 2, fields.size());
        assertEquals("First field name should be field1", "field1", fields.getFirst().name());
        assertEquals("Second field name should be field2", "field2", fields.get(1).name());

        var expectedMethods = List.of("method1", "method2");
        var methods = semantics.getSymbolTable().getMethods().stream()
                .filter(m -> expectedMethods.contains(m.name()))
                .toList();

        assertEquals("Number of methods should be 2", 2, methods.size());
        assertEquals("First method name should be method1", "method1", methods.getFirst().name());
        assertEquals("Second method name should be method2", "method2", methods.get(1).name());
    }
}