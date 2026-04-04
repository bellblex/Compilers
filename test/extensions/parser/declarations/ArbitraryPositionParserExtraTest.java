package extensions.parser.declarations;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.CLASS;

public class ArbitraryPositionParserExtraTest extends JmmTestEnv {

    public ArbitraryPositionParserExtraTest() {
        super("", "");
    }

    @Test
    public void testFieldMethodMethodField() {
        setDescription("Field, method, method, field inside a class should parse");
        parseSnippet("""
                class A {
                    int a;
                    void f1() {}
                    void f2() {}
                    boolean b;
                }""", CLASS);
    }

    @Test
    public void testMethodFieldMethodFieldMethod() {
        setDescription("Methods and fields interleaved multiple times should parse");
        parseSnippet("""
                class A {
                    void f1() {}
                    int a;
                    void f2() {}
                    boolean b;
                    void f3() {}
                }""", CLASS);
    }

    @Test
    public void testInterleavedWithArrayAndObjectFields() {
        setDescription("Arbitrarily interleaved methods with array and object fields should parse");
        parseSnippet("""
                class A {
                    int[] values;
                    void init() {}
                    String name;
                    void clear() {}
                }""", CLASS);
    }

    @Test
    public void testOnlyMethodsStillParse() {
        setDescription("A class with only methods should still parse with arbitrary-position grammar");
        parseSnippet("""
                class A {
                    void f1() {}
                    int f2() { return 0; }
                }""", CLASS);
    }

    @Test
    public void testOnlyFieldsStillParse() {
        setDescription("A class with only fields should still parse with arbitrary-position grammar");
        parseSnippet("""
                class A {
                    int a;
                    boolean b;
                    String s;
                }""", CLASS);
    }
}