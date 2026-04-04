package extensions.semantics.declarations;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class ArbitraryPositionSemanticsExtraTest extends JmmTestEnv {

    public ArbitraryPositionSemanticsExtraTest() {
        super("", "");
    }

    @Test
    public void testFieldDeclaredAfterTwoMethods() {
        setDescription("A field declared after multiple methods should still be accessible from earlier methods");
        symbolTableFromSnippet("""
                package x;
                class FieldDeclaredAfterTwoMethods {
                    int method1() {
                        return field;
                    }

                    int method2() {
                        return 0;
                    }

                    int field;
                }""", false);
    }

    @Test
    public void testInterleavedFieldsAccessedFromMethods() {
        setDescription("Methods should access fields correctly even when fields and methods are interleaved");
        symbolTableFromSnippet("""
                package x;
                class InterleavedFieldsAccessedFromMethods {
                    int field1;

                    int method1() {
                        return field2;
                    }

                    int field2;

                    int method2() {
                        return field1;
                    }
                }""", false);
    }
}