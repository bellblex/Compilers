package core.semantics.statements;

import org.junit.Test;

public class ReturnSemanticAnalysisExtraTest extends pt.up.fe.comp.test.env.JmmTestEnv {

    public ReturnSemanticAnalysisExtraTest() {
        super("", "");
    }

    @Test
    public void returnBooleanLiteralAndUnaryExpression() {
        setDescription("Test boolean returns with literals and unary expressions");
        semanticsFromSnippet("""
                package x;
                class ReturnBooleanLiteralOk {
                    boolean foo() {
                        return true;
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class ReturnUnaryBooleanOk {
                    boolean foo() {
                        return !false;
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class ReturnUnaryBooleanFail {
                    int foo() {
                        return !false;
                    }
                }""", true);
    }

    @Test
    public void returnFieldValue() {
        setDescription("Test returning a field value with matching and mismatching types");
        semanticsFromSnippet("""
                package x;
                class ReturnFieldOk {
                    int value;

                    int foo() {
                        return value;
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class ReturnFieldFail {
                    boolean value;

                    int foo() {
                        return value;
                    }
                }""", true);
    }

    @Test
    public void returnMethodCallValue() {
        setDescription("Test returning a method call value with matching and mismatching types");
        semanticsFromSnippet("""
                package x;
                class ReturnMethodCallOk {
                    int value() { return 1; }

                    int foo() {
                        return this.value();
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class ReturnMethodCallFail {
                    boolean value() { return true; }

                    int foo() {
                        return this.value();
                    }
                }""", true);
    }

    @Test
    public void returnThisReference() {
        setDescription("Test returning this when the declared return type matches the current class");
        semanticsFromSnippet("""
                package x;
                class A {
                    A self() {
                        return this;
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class A {
                    boolean self() {
                        return this;
                    }
                }""", true);
    }

    @Test
    public void returnNewObject() {
        setDescription("Test returning new object values with matching and mismatching class types");
        semanticsFromSnippet("""
                package x;
                class A {
                    A foo() {
                        return new A();
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class A {
                    String foo() {
                        return new A();
                    }
                }""", true);
    }

    @Test
    public void returnNoExpressionInNonVoidMethod() {
        setDescription("Test empty return in a non-void method");
        semanticsFromSnippet("""
                package x;
                class A {
                    int foo() {
                        return;
                    }
                }""", true);
    }
}