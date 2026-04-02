package extensions.semantics.statements;

import org.junit.Test;

public class DoWhileSemanticAnalysisExtraTest extends pt.up.fe.comp.test.env.JmmTestEnv {

    public DoWhileSemanticAnalysisExtraTest() {
        super("", "");
    }

    @Test
    public void doWhileBooleanLiteralCondition() {
        setDescription("A do-while loop can use a boolean literal as condition");
        semanticsFromSnippet("""
                package x;
                class DoWhileBooleanLiteralOk {
                    int something() {
                        int res;
                        res = 0;
                        do {
                            res = res + 1;
                        } while (true);
                        return res;
                    }
                }""", false);
    }

    @Test
    public void doWhileNegatedBooleanCondition() {
        setDescription("A do-while loop can use a negated boolean expression");
        semanticsFromSnippet("""
                package x;
                class DoWhileNegatedBooleanOk {
                    int something(boolean value) {
                        int res;
                        res = 0;
                        do {
                            res = res + 1;
                        } while (!value);
                        return res;
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class DoWhileNegatedIntFail {
                    int something(int value) {
                        int res;
                        res = 0;
                        do {
                            res = res + 1;
                        } while (!value);
                        return res;
                    }
                }""", true);
    }

    @Test
    public void doWhileIntegerLiteralConditionFails() {
        setDescription("A do-while loop should reject integer conditions");
        semanticsFromSnippet("""
                package x;
                class DoWhileIntegerLiteralFail {
                    int something() {
                        int res;
                        res = 0;
                        do {
                            res = res + 1;
                        } while (1);
                        return res;
                    }
                }""", true);
    }

    @Test
    public void doWhileFieldBooleanCondition() {
        setDescription("A do-while loop can use a boolean field as condition");
        semanticsFromSnippet("""
                package x;
                class DoWhileFieldBooleanOk {
                    boolean cond;
                    int something() {
                        int res;
                        res = 0;
                        do {
                            res = res + 1;
                            cond = false;
                        } while (cond);
                        return res;
                    }
                }""", false);
    }
}