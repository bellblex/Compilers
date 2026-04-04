package extensions.semantics.declarations;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class FieldInitializerSemanticsExtraTest extends JmmTestEnv {

    public FieldInitializerSemanticsExtraTest() {
        super("", "");
    }

    @Test
    public void testFieldInitializerBooleanExpression() {
        setDescription("Boolean field initializer with a boolean expression should be accepted");
        semanticsFromSnippet("""
                package x;
                class A {
                    boolean b = 1 < 2;
                }""", false);

        semanticsFromSnippet("""
                package x;
                class A {
                    boolean b = !false;
                }""", false);
    }

    @Test
    public void testFieldInitializerWrongExpressionType() {
        setDescription("Field initializer with expression of incompatible type should report an error");
        semanticsFromSnippet("""
                package x;
                class A {
                    int a = 1 < 2;
                }""", true);

        semanticsFromSnippet("""
                package x;
                class A {
                    boolean b = 1 + 2;
                }""", true);
    }

    @Test
    public void testFieldInitializerWrongObjectType() {
        setDescription("Field initializer with object of incompatible class type should report an error");
        semanticsFromSnippet("""
                package x;
                class A {
                    A a = new String();
                }""", true);

        semanticsFromSnippet("""
                package x;
                class A {
                    String s = new A();
                }""", true);
    }

    @Test
    public void testFieldInitializerMethodInvocationWrongType() {
        setDescription("Method invocation used as field initializer should respect the declared field type");
        semanticsFromSnippet("""
                package x;
                class A {
                    boolean b = this.init();
                    int init() { return 0; }
                }""", true);

        semanticsFromSnippet("""
                package x;
                class A {
                    int a = this.init();
                    int init() { return 0; }
                }""", false);
    }
}