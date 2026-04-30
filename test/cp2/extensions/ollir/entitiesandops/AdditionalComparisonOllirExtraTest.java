package cp2.extensions.ollir.entitiesandops;

import org.junit.Test;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.OperationType;
import org.specs.comp.ollir.inst.BinaryOpInstruction;
import pt.up.fe.comp.test.env.OllirTestEnv;

public class AdditionalComparisonOllirExtraTest extends OllirTestEnv {
    private static final String BASE_PATH = "cp2/extensions/ollir/entitiesandops/jmm/";
    private static final String RESOURCES_LOCATION = "test";

    public AdditionalComparisonOllirExtraTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    public ClassUnit toOllir(String resourceName) {
        var ollirResult = jmmToOllir(resourceName);
        var classUnit = ollirResult.getOllirClass();

        assertNotNull("Ollir class unit should not be null", classUnit);
        assertEquals("Class name not what was expected", resourceName.replace(".jmm", ""), classUnit.getClassName());

        return classUnit;
    }

    public Method toOllir(String resourceName, String methodName) {
        var classUnit = toOllir(resourceName);
        var method = classUnit.getMethods().stream()
                .filter(m -> m.getMethodName().equals(methodName))
                .findFirst();

        assertEquals("Method '" + methodName + "' should exist", true, method.isPresent());

        return method.orElseThrow();
    }

    @Test
    public void testGreaterThan() {
        var method = toOllir("GreaterThanSimple.jmm", "method");

        assertAtLeast(method, BinaryOpInstruction.class, OperationType.GTH, 1);
    }

    @Test
    public void testLessOrEqual() {
        var method = toOllir("LessOrEqualSimple.jmm", "method");

        assertAtLeast(method, BinaryOpInstruction.class, OperationType.LTE, 1);
    }

    @Test
    public void testGreaterOrEqual() {
        var method = toOllir("GreaterOrEqualSimple.jmm", "method");

        assertAtLeast(method, BinaryOpInstruction.class, OperationType.GTE, 1);
    }

    @Test
    public void testEquals() {
        var method = toOllir("EqualsSimple.jmm", "method");

        assertAtLeast(method, BinaryOpInstruction.class, OperationType.EQ, 1);
    }

    @Test
    public void testNotEquals() {
        var method = toOllir("NotEqualsSimple.jmm", "method");

        assertAtLeast(method, BinaryOpInstruction.class, OperationType.NEQ, 1);
    }

    @Test
    public void testComparisonAfterArithmetic() {
        var method = toOllir("ComparisonAfterArithmetic.jmm", "method");

        var add = assertAtLeast(method, BinaryOpInstruction.class, OperationType.ADD, 1).getFirst();
        var mul = assertAtLeast(method, BinaryOpInstruction.class, OperationType.MUL, 1).getFirst();
        var gth = assertAtLeast(method, BinaryOpInstruction.class, OperationType.GTH, 1).getFirst();

        assertOrder(method, add, gth);
        assertOrder(method, mul, gth);
    }
}