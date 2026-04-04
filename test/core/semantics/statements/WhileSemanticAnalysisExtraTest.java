package core.semantics.statements;

import org.junit.Test;

public class WhileSemanticAnalysisExtraTest extends pt.up.fe.comp.test.env.JmmTestEnv {

    public WhileSemanticAnalysisExtraTest() {
        super("", "");
    }

    @Test
    public void whileBooleanLiteralCondition() {
        setDescription("Test that a while-loop accepts a boolean literal as condition");
        semanticsFromSnippet("""
                package x;
                class WhileBooleanLiteralOk {
                    int foo() {
                        int i;
                        i = 0;
                        while (true) {
                            return i;
                        }
                    }
                }""", false);
    }

    @Test
    public void whileUnaryBooleanCondition() {
        setDescription("Test that a while-loop accepts a negated boolean condition and rejects negated int");
        semanticsFromSnippet("""
                package x;
                class WhileUnaryBooleanOk {
                    int foo(boolean cond) {
                        int i;
                        i = 0;
                        while (!cond) {
                            return i;
                        }
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class WhileUnaryBooleanFail {
                    int foo(int cond) {
                        int i;
                        i = 0;
                        while (!cond) {
                            return i;
                        }
                    }
                }""", true);
    }

    @Test
    public void whileFieldBooleanCondition() {
        setDescription("Test that a while-loop accepts a boolean field as condition");
        semanticsFromSnippet("""
                package x;
                class WhileFieldBooleanOk {
                    boolean cond;
                    int foo() {
                        int i;
                        i = 0;
                        while (cond) {
                            return i;
                        }
                    }
                }""", false);
    }

    @Test
    public void whileMethodCallCondition() {
        setDescription("Test that a while-loop accepts a boolean-returning call and rejects an int-returning call");
        semanticsFromSnippet("""
                package x;
                class WhileMethodCallOk {
                    boolean cond() { return true; }

                    int foo() {
                        int i;
                        i = 0;
                        while (this.cond()) {
                            return i;
                        }
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class WhileMethodCallFail {
                    int cond() { return 1; }

                    int foo() {
                        int i;
                        i = 0;
                        while (this.cond()) {
                            return i;
                        }
                    }
                }""", true);
    }
}