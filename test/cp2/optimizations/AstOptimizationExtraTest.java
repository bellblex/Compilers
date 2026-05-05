package cp2.optimizations;

import org.junit.Test;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.test.env.JmmTestEnv;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.jmm.ast.JmmKind;
import pt.up.fe.comp2026.optimization.ast.cleanup.AstOptimizationBranchElimination;
import pt.up.fe.comp2026.optimization.ast.cleanup.AstOptimizationDeadCodeElimination;
import pt.up.fe.comp2026.optimization.ast.constprop.AstOptimizationFoldingPropagation;
import pt.up.fe.comp2026.optimization.ast.constprop.ConstantFoldingVisitor;
import pt.up.fe.comp2026.optimization.ast.constprop.ConstantPropagationVisitor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class AstOptimizationExtraTest extends JmmTestEnv {

    public AstOptimizationExtraTest() {
        super("", "");
    }

    private enum OptMode {
        FOLDING_ONLY,
        PROPAGATION_ONLY,
        BRANCH_ELIMINATION_ONLY,
        DEAD_CODE_ELIMINATION_ONLY,
        FULL_FIXED_POINT
    }

    private OptimizationRun optimize(String description, String code, OptMode mode) {
        var fullCode = """
                package test;
                
                %s
                """.formatted(code);

        var semantics = semanticsFromSnippet(fullCode, false);
        var root = semantics.getRootNode();

        var beforeTree = treeOf(root);

        boolean changed;

        switch (mode) {
            case FOLDING_ONLY -> {
                var folding = new ConstantFoldingVisitor();
                folding.visit(root);
                changed = folding.hasChanged();
            }

            case PROPAGATION_ONLY -> {
                var types = new TypeUtils(semantics.getSymbolTable());
                var propagation = new ConstantPropagationVisitor(types);
                propagation.visit(root, null);
                changed = propagation.hasChanged();
            }

            case BRANCH_ELIMINATION_ONLY -> {
                var branchElimination = new AstOptimizationBranchElimination();
                changed = branchElimination.optimize(root);
            }

            case DEAD_CODE_ELIMINATION_ONLY -> {
                var deadCodeElimination = new AstOptimizationDeadCodeElimination();
                changed = deadCodeElimination.optimize(root);
            }

            case FULL_FIXED_POINT -> {
                var optimizer = new AstOptimizationFoldingPropagation(semantics.getSymbolTable());
                changed = optimizer.optimize(root);
            }

            default -> throw new RuntimeException("Unknown optimization mode: " + mode);
        }

        var afterTree = treeOf(root);

        printOptimizationLog(description, mode, beforeTree, afterTree, changed);

        return new OptimizationRun(root, beforeTree, afterTree, changed);
    }

    private void printOptimizationLog(
            String description,
            OptMode mode,
            String beforeTree,
            String afterTree,
            boolean changed
    ) {
        System.out.println();
        System.out.println("============================================================");
        System.out.println("OPTIMIZATION TEST: " + description);
        System.out.println("Mode: " + mode);
        System.out.println("Changed AST? " + changed);
        System.out.println("---------------------- BEFORE ------------------------------");
        System.out.println(beforeTree);
        System.out.println("----------------------- AFTER ------------------------------");
        System.out.println(afterTree);
        System.out.println("============================================================");
        System.out.println();
    }

    // ---------------------------------------------------------------------
    // Folding only
    // ---------------------------------------------------------------------

    @Test
    public void testFoldingOnlyArithmetic() {
        var description = "folding only: 10 + 5 should fold to 15";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;
                        a = 10 + 5;
                        return a;
                    }
                }
                """, OptMode.FOLDING_ONLY);

        var assignA = findAssign(run.root, "a").orElseThrow();
        var ret = findFirstReturn(run.root).orElseThrow();

        assertIntegerLiteral(assignA.getChild(0), "15");

        check(
                containsVarRef(ret.getChild(0), "a"),
                "Folding only should not propagate return a to return 15"
        );
    }

    @Test
    public void testFoldingOnlyComparison() {
        var description = "folding only: 3 < 5 should fold to true";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public boolean foo() {
                        boolean a;
                        a = 3 < 5;
                        return a;
                    }
                }
                """, OptMode.FOLDING_ONLY);

        var assignA = findAssign(run.root, "a").orElseThrow();

        assertBooleanLiteral(assignA.getChild(0), "true");
    }

    @Test
    public void testFoldingOnlyBoolean() {
        var description = "folding only: true && false should fold to false";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public boolean foo() {
                        boolean a;
                        a = true && false;
                        return a;
                    }
                }
                """, OptMode.FOLDING_ONLY);

        var assignA = findAssign(run.root, "a").orElseThrow();

        assertBooleanLiteral(assignA.getChild(0), "false");
    }

    // ---------------------------------------------------------------------
    // Propagation only
    // ---------------------------------------------------------------------

    @Test
    public void testPropagationOnlyReplacesVarRefsButDoesNotFold() {
        var description = "propagation only: a should become 10 inside b = a + 5, but 10 + 5 is not folded";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;
                        int b;

                        a = 10;
                        b = a + 5;

                        return b;
                    }
                }
                """, OptMode.PROPAGATION_ONLY);

        var assignB = findAssign(run.root, "b").orElseThrow();
        var rhs = assignB.getChild(0);

        check(BINARY_EXPR.check(rhs), "Propagation only should keep b RHS as BinaryExpr, got: " + rhs);
        assertIntegerLiteral(rhs.getChild(0), "10");
        assertIntegerLiteral(rhs.getChild(1), "5");
    }

    @Test
    public void testPropagationOnlyReassignmentKillsConstant() {
        var description = "propagation only: after a = x, old constant value of a must not be reused";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo(int x) {
                        int a;
                        int b;
                        int c;

                        a = 10;
                        b = a + 1;
                        a = x;
                        c = a + 1;

                        return c;
                    }
                }
                """, OptMode.PROPAGATION_ONLY);

        var assignB = findAssign(run.root, "b").orElseThrow();
        var assignC = findAssign(run.root, "c").orElseThrow();

        var rhsB = assignB.getChild(0);
        check(BINARY_EXPR.check(rhsB), "Propagation only should keep b RHS as BinaryExpr, got: " + rhsB);
        assertIntegerLiteral(rhsB.getChild(0), "10");

        check(
                containsVarRef(assignC.getChild(0), "a"),
                "c = a + 1 should still contain VarRefExpr a after a = x"
        );
    }

    // ---------------------------------------------------------------------
    // Branch elimination only
    // ---------------------------------------------------------------------

    @Test
    public void testBranchEliminationOnlyTrueCondition() {
        var description = "branch elimination only: if (true) should keep then branch";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;

                        if (true) {
                            a = 1;
                        } else {
                            a = 2;
                        }

                        return a;
                    }
                }
                """, OptMode.BRANCH_ELIMINATION_ONLY);

        checkEquals("0", Integer.toString(countKind(run.root, IF_STMT)));

        check(
                hasAssignWithIntegerLiteral(run.root, "a", "1"),
                "Then branch assignment a = 1 should remain"
        );

        check(
                !hasAssignWithIntegerLiteral(run.root, "a", "2"),
                "Else branch assignment a = 2 should be removed"
        );
    }

    @Test
    public void testBranchEliminationOnlyFalseCondition() {
        var description = "branch elimination only: if (false) should keep else branch";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;

                        if (false) {
                            a = 1;
                        } else {
                            a = 2;
                        }

                        return a;
                    }
                }
                """, OptMode.BRANCH_ELIMINATION_ONLY);

        checkEquals("0", Integer.toString(countKind(run.root, IF_STMT)));

        check(
                !hasAssignWithIntegerLiteral(run.root, "a", "1"),
                "Then branch assignment a = 1 should be removed"
        );

        check(
                hasAssignWithIntegerLiteral(run.root, "a", "2"),
                "Else branch assignment a = 2 should remain"
        );
    }

    @Test
    public void testBranchEliminationOnlyFalseWithoutElse() {
        var description = "branch elimination only: if (false) without else should become empty compound statement";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;

                        a = 0;

                        if (false) {
                            a = 1;
                        }

                        return a;
                    }
                }
                """, OptMode.BRANCH_ELIMINATION_ONLY);

        checkEquals("0", Integer.toString(countKind(run.root, IF_STMT)));

        check(
                hasAssignWithIntegerLiteral(run.root, "a", "0"),
                "Original assignment a = 0 should remain"
        );

        check(
                !hasAssignWithIntegerLiteral(run.root, "a", "1"),
                "Dead then branch assignment a = 1 should be removed"
        );
    }

    // ---------------------------------------------------------------------
    // Dead code elimination only
    // ---------------------------------------------------------------------

    @Test
    public void testDeadCodeOnlyRemovesStatementsAfterReturn() {
        var description = "dead code only: statements after return should be removed";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;

                        return 1;

                        a = 2;
                    }
                }
                """, OptMode.DEAD_CODE_ELIMINATION_ONLY);

        check(
                hasReturnWithIntegerLiteral(run.root, "1"),
                "return 1 should remain"
        );

        check(
                !hasAssignWithIntegerLiteral(run.root, "a", "2"),
                "assignment after return should be removed"
        );
    }

    @Test
    public void testDeadCodeOnlyRemovesWhileFalse() {
        var description = "dead code only: while(false) body should be removed";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;

                        a = 0;

                        while (false) {
                            a = 1;
                        }

                        return a;
                    }
                }
                """, OptMode.DEAD_CODE_ELIMINATION_ONLY);

        checkEquals("0", Integer.toString(countKind(run.root, WHILE_STMT)));

        check(
                hasAssignWithIntegerLiteral(run.root, "a", "0"),
                "a = 0 should remain"
        );

        check(
                !hasAssignWithIntegerLiteral(run.root, "a", "1"),
                "while(false) body assignment a = 1 should be removed"
        );
    }

    @Test
    public void testDeadCodeOnlyIfBothBranchesReturnRemovesFollowingCode() {
        var description = "dead code only: if both branches return, following statements are unreachable";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo(boolean cond) {
                        int a;

                        if (cond) {
                            return 1;
                        } else {
                            return 2;
                        }

                        a = 3;
                        return a;
                    }
                }
                """, OptMode.DEAD_CODE_ELIMINATION_ONLY);

        check(
                hasReturnWithIntegerLiteral(run.root, "1"),
                "return 1 should remain"
        );

        check(
                hasReturnWithIntegerLiteral(run.root, "2"),
                "return 2 should remain"
        );

        check(
                !hasAssignWithIntegerLiteral(run.root, "a", "3"),
                "statement after returning if/else should be removed"
        );

        checkEquals(
                "2",
                Integer.toString(countKind(run.root, RETURN_STMT))
        );
    }

    // ---------------------------------------------------------------------
    // Full fixed-point optimizer:
    // propagation + folding + branch elimination + dead code elimination
    // ---------------------------------------------------------------------

    @Test
    public void testFullOptimizerConstantPropagationAndFolding() {
        var description = "full optimizer: propagation and folding should run until fixed point";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;
                        int b;
                        int c;

                        a = 10;
                        b = a + 5;
                        c = b + a;

                        return c;
                    }
                }
                """, OptMode.FULL_FIXED_POINT);

        var assignB = findAssign(run.root, "b").orElseThrow();
        var assignC = findAssign(run.root, "c").orElseThrow();
        var ret = findFirstReturn(run.root).orElseThrow();

        assertIntegerLiteral(assignB.getChild(0), "15");
        assertIntegerLiteral(assignC.getChild(0), "25");
        assertIntegerLiteral(ret.getChild(0), "25");
    }

    @Test
    public void testFullOptimizerBranchEliminationAfterFoldingCondition() {
        var description = "full optimizer: folded condition should enable branch elimination";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;
                        int b;

                        if (3 < 5) {
                            a = 10;
                        } else {
                            a = 20;
                        }

                        b = a + 1;

                        return b;
                    }
                }
                """, OptMode.FULL_FIXED_POINT);

        checkEquals("0", Integer.toString(countKind(run.root, IF_STMT)));

        var assignB = findAssign(run.root, "b").orElseThrow();
        var ret = findFirstReturn(run.root).orElseThrow();

        assertIntegerLiteral(assignB.getChild(0), "11");
        assertIntegerLiteral(ret.getChild(0), "11");

        check(
                hasAssignWithIntegerLiteral(run.root, "a", "10"),
                "Live branch assignment a = 10 should remain"
        );

        check(
                !hasAssignWithIntegerLiteral(run.root, "a", "20"),
                "Dead branch assignment a = 20 should be removed"
        );
    }

    @Test
    public void testFullOptimizerBranchEliminationEnablesMorePropagation() {
        var description = "full optimizer: branch elimination should expose more propagation in next iteration";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;
                        int b;

                        a = 0;

                        if (true) {
                            a = 10;
                        } else {
                            a = 20;
                        }

                        b = a + 1;

                        return b;
                    }
                }
                """, OptMode.FULL_FIXED_POINT);

        checkEquals("0", Integer.toString(countKind(run.root, IF_STMT)));

        var assignB = findAssign(run.root, "b").orElseThrow();
        var ret = findFirstReturn(run.root).orElseThrow();

        assertIntegerLiteral(assignB.getChild(0), "11");
        assertIntegerLiteral(ret.getChild(0), "11");
    }

    @Test
    public void testFullOptimizerDeadCodeAfterReturn() {
        var description = "full optimizer: dead code after return should be removed";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;

                        a = 1;
                        return a;

                        a = 2;
                    }
                }
                """, OptMode.FULL_FIXED_POINT);

        check(
                hasReturnWithIntegerLiteral(run.root, "1"),
                "return a should become return 1"
        );

        check(
                !hasAssignWithIntegerLiteral(run.root, "a", "2"),
                "dead assignment a = 2 after return should be removed"
        );
    }

    @Test
    public void testFullOptimizerWhileFalseAfterFoldingCondition() {
        var description = "full optimizer: folded while(false) should be removed";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;

                        a = 0;

                        while (1 > 2) {
                            a = 1;
                        }

                        return a;
                    }
                }
                """, OptMode.FULL_FIXED_POINT);

        checkEquals("0", Integer.toString(countKind(run.root, WHILE_STMT)));

        check(
                hasAssignWithIntegerLiteral(run.root, "a", "0"),
                "a = 0 should remain"
        );

        check(
                !hasAssignWithIntegerLiteral(run.root, "a", "1"),
                "dead while body assignment a = 1 should be removed"
        );

        check(
                hasReturnWithIntegerLiteral(run.root, "0"),
                "return a should become return 0"
        );
    }

    @Test
    public void testFullOptimizerBranchEliminationAndDeadCodeTogether() {
        var description = "full optimizer: branch elimination should expose dead code after return";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;

                        if (3 < 5) {
                            return 10;
                        } else {
                            return 20;
                        }

                        a = 99;
                        return a;
                    }
                }
                """, OptMode.FULL_FIXED_POINT);

        checkEquals("0", Integer.toString(countKind(run.root, IF_STMT)));

        check(
                hasReturnWithIntegerLiteral(run.root, "10"),
                "live branch return 10 should remain"
        );

        check(
                !hasReturnWithIntegerLiteral(run.root, "20"),
                "dead else branch return 20 should be removed"
        );

        check(
                !hasAssignWithIntegerLiteral(run.root, "a", "99"),
                "dead assignment after return should be removed"
        );

        checkEquals(
                "1",
                Integer.toString(countKind(run.root, RETURN_STMT))
        );
    }

    @Test
    public void testFullOptimizerIfWithoutElseMakesVariableUnknown() {
        var description = "full optimizer: if assigning only in one branch should make variable unknown after join";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo(boolean cond) {
                        int a;
                        int b;

                        a = 10;

                        if (cond) {
                            a = 20;
                        }

                        b = a + 1;

                        return b;
                    }
                }
                """, OptMode.FULL_FIXED_POINT);

        var assignB = findAssign(run.root, "b").orElseThrow();

        check(
                containsVarRef(assignB.getChild(0), "a"),
                "b = a + 1 should still contain a because a could be 10 or 20"
        );

        check(
                !isIntegerLiteral(assignB.getChild(0), "21"),
                "b should not be folded to 21"
        );
    }

    @Test
    public void testFullOptimizerWhileAssignedVariableBecomesUnknown() {
        var description = "full optimizer: variable assigned inside while should not keep pre-loop constant after loop";
        setDescription(description);

        var run = optimize(description, """
                class Test {
                    public int foo() {
                        int a;
                        int b;

                        a = 0;

                        while (a < 10) {
                            a = a + 1;
                        }

                        b = a + 1;

                        return b;
                    }
                }
                """, OptMode.FULL_FIXED_POINT);

        var assignB = findAssign(run.root, "b").orElseThrow();

        check(
                containsVarRef(assignB.getChild(0), "a"),
                "b = a + 1 should still contain a after the loop"
        );

        check(
                !isIntegerLiteral(assignB.getChild(0), "1"),
                "b should not be folded using pre-loop a = 0"
        );
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private Optional<JmmNode> findAssign(JmmNode root, String varName) {
        return collect(root).stream()
                .filter(ASSIGN_STMT::check)
                .filter(node -> node.get(JmmAttributes.ASSIGN_STMT.VAR).equals(varName))
                .findFirst();
    }

    private Optional<JmmNode> findFirstReturn(JmmNode root) {
        return collect(root).stream()
                .filter(RETURN_STMT::check)
                .findFirst();
    }

    private boolean hasAssignWithIntegerLiteral(JmmNode root, String varName, String value) {
        return collect(root).stream()
                .filter(ASSIGN_STMT::check)
                .filter(node -> node.get(JmmAttributes.ASSIGN_STMT.VAR).equals(varName))
                .map(node -> node.getChild(0))
                .anyMatch(rhs -> isIntegerLiteral(rhs, value));
    }

    private boolean hasReturnWithIntegerLiteral(JmmNode root, String value) {
        return collect(root).stream()
                .filter(RETURN_STMT::check)
                .map(node -> node.getChild(0))
                .anyMatch(expr -> isIntegerLiteral(expr, value));
    }

    private int countKind(JmmNode root, JmmKind kind) {
        var count = 0;

        for (var node : collect(root)) {
            if (kind.check(node)) {
                count++;
            }
        }

        return count;
    }

    private List<JmmNode> collect(JmmNode root) {
        var nodes = new ArrayList<JmmNode>();
        collect(root, nodes);
        return nodes;
    }

    private void collect(JmmNode node, List<JmmNode> nodes) {
        nodes.add(node);

        for (var child : node.getChildren()) {
            collect(child, nodes);
        }
    }

    private boolean containsVarRef(JmmNode node, String name) {
        if (VAR_REF_EXPR.check(node)
                && node.get(JmmAttributes.VAR_REF_EXPR.NAME).equals(name)) {
            return true;
        }

        for (var child : node.getChildren()) {
            if (containsVarRef(child, name)) {
                return true;
            }
        }

        return false;
    }

    private boolean isIntegerLiteral(JmmNode node, String value) {
        return INTEGER_LITERAL.check(node)
                && node.get(JmmAttributes.INTEGER_LITERAL.VALUE).equals(value);
    }

    private boolean isBooleanLiteral(JmmNode node, String value) {
        return BOOLEAN_LITERAL.check(node)
                && node.get(JmmAttributes.BOOLEAN_LITERAL.VALUE).equals(value);
    }

    private void assertIntegerLiteral(JmmNode node, String value) {
        check(INTEGER_LITERAL.check(node), "Expected IntegerLiteral, got: " + node);
        checkEquals(value, node.get(JmmAttributes.INTEGER_LITERAL.VALUE));
    }

    private void assertBooleanLiteral(JmmNode node, String value) {
        check(BOOLEAN_LITERAL.check(node), "Expected BooleanLiteral, got: " + node);
        checkEquals(value, node.get(JmmAttributes.BOOLEAN_LITERAL.VALUE));
    }

    private void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private void checkEquals(String expected, String actual) {
        if (!expected.equals(actual)) {
            throw new AssertionError("Expected '" + expected + "', got '" + actual + "'");
        }
    }

    private String treeOf(JmmNode root) {
        var builder = new StringBuilder();
        treeOf(root, builder, "");
        return builder.toString();
    }

    private void treeOf(JmmNode node, StringBuilder builder, String prefix) {
        builder.append(prefix)
                .append(node)
                .append("\n");

        for (var child : node.getChildren()) {
            treeOf(child, builder, prefix + "  ");
        }
    }

    private static class OptimizationRun {
        final JmmNode root;
        final String beforeTree;
        final String afterTree;
        final boolean changed;

        OptimizationRun(JmmNode root, String beforeTree, String afterTree, boolean changed) {
            this.root = root;
            this.beforeTree = beforeTree;
            this.afterTree = afterTree;
            this.changed = changed;
        }
    }
}