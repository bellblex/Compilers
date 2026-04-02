package extensions.semantics.statements;

import org.junit.Test;

public class ForStmtSemanticAnalysisExtraTest extends pt.up.fe.comp.test.env.JmmTestEnv {

    public ForStmtSemanticAnalysisExtraTest() {
        super("", "");
    }

    @Test
    public void forMissingConditionIsAllowed() {
        setDescription("A for-loop without condition should be semantically valid");
        semanticsFromSnippet("""
                package x;
                class ForNoConditionOk {
                    int something(int value) {
                        int res;
                        for(res = 0; ; res = res + 1) {
                            return res;
                        }
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class ForCompletelyEmptyOk {
                    int something() {
                        for(;;) {
                            return 0;
                        }
                    }
                }""", false);
    }

    @Test
    public void forBooleanLiteralCondition() {
        setDescription("A for-loop condition can be a boolean literal");
        semanticsFromSnippet("""
                package x;
                class ForBooleanLiteralOk {
                    int something() {
                        int res;
                        for(res = 0; true; res = res + 1) {
                            return res;
                        }
                    }
                }""", false);
    }

    @Test
    public void forNegatedBooleanCondition() {
        setDescription("A for-loop condition can be a negated boolean expression");
        semanticsFromSnippet("""
                package x;
                class ForNegatedBooleanOk {
                    int something(boolean value) {
                        int res;
                        for(res = 0; !value; res = res + 1) {
                            return res;
                        }
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class ForNegatedIntFail {
                    int something(int value) {
                        int res;
                        for(res = 0; !value; res = res + 1) {
                            return res;
                        }
                    }
                }""", true);
    }

    @Test
    public void forInitWrongLiteralAssignment() {
        setDescription("A for-loop init assignment should reject incompatible literal types");
        semanticsFromSnippet("""
                package x;
                class ForInitWrongLiteralFail {
                    int something() {
                        int res;
                        for(res = true; 0 < 1; res = res + 1) {
                        }
                        return res;
                    }
                }""", true);
    }

    @Test
    public void forUpdateWrongLiteralAssignment() {
        setDescription("A for-loop update assignment should reject incompatible literal types");
        semanticsFromSnippet("""
                package x;
                class ForUpdateWrongLiteralFail {
                    int something() {
                        int res;
                        for(res = 0; res < 10; res = false) {
                        }
                        return res;
                    }
                }""", true);
    }

    @Test
    public void forConditionValidButAssignmentsInvalid() {
        setDescription("Even with a valid boolean condition, invalid for assignments should fail");
        semanticsFromSnippet("""
                package x;
                class ForAssignmentsStillFail {
                    int something(boolean cond) {
                        int res;
                        for(res = true; cond; res = res + 1) {
                        }
                        return res;
                    }
                }""", true);

        semanticsFromSnippet("""
                package x;
                class ForAssignmentsStillFail2 {
                    int something(boolean cond) {
                        int res;
                        for(res = 0; cond; res = cond) {
                        }
                        return res;
                    }
                }""", true);
    }
}