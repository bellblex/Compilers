package core.semantics.statements;

import org.junit.Test;

public class IfElseSemanticAnalysisExtraTest extends pt.up.fe.comp.test.env.JmmTestEnv {

    public IfElseSemanticAnalysisExtraTest() {
        super("", "");
    }

    @Test
    public void ifElseBooleanLiteralCondition() {
        setDescription("Test that an if/else block accepts a boolean literal as condition");
        semanticsFromSnippet("""
                package x;
                class IfElseBooleanLiteralOk {
                    int foo() {
                        if (true) {
                            return 1;
                        } else {
                            return 2;
                        }
                    }
                }""", false);
    }

    @Test
    public void ifElseUnaryBooleanCondition() {
        setDescription("Test that an if/else block accepts a negated boolean condition and rejects negated int");
        semanticsFromSnippet("""
                package x;
                class IfElseUnaryBooleanOk {
                    int foo(boolean cond) {
                        if (!cond) {
                            return 1;
                        } else {
                            return 2;
                        }
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class IfElseUnaryBooleanFail {
                    int foo(int cond) {
                        if (!cond) {
                            return 1;
                        } else {
                            return 2;
                        }
                    }
                }""", true);
    }

    @Test
    public void ifElseFieldBooleanCondition() {
        setDescription("Test that an if/else block accepts a boolean field as condition");
        semanticsFromSnippet("""
                package x;
                class IfElseFieldBooleanOk {
                    boolean cond;
                    int foo() {
                        if (cond) {
                            return 1;
                        } else {
                            return 0;
                        }
                    }
                }""", false);
    }

    @Test
    public void ifElseMethodCallCondition() {
        setDescription("Test that an if/else block accepts a boolean-returning call and rejects an int-returning call");
        semanticsFromSnippet("""
                package x;
                class IfElseMethodCallOk {
                    boolean cond() { return true; }

                    int foo() {
                        if (this.cond()) {
                            return 1;
                        } else {
                            return 0;
                        }
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class IfElseMethodCallFail {
                    int cond() { return 1; }

                    int foo() {
                        if (this.cond()) {
                            return 1;
                        } else {
                            return 0;
                        }
                    }
                }""", true);
    }
}