package cp2.extensions.ollir.entitiesandops;

import org.junit.Test;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.OperationType;
import org.specs.comp.ollir.inst.BinaryOpInstruction;
import org.specs.comp.ollir.inst.CondBranchInstruction;
import org.specs.comp.ollir.inst.UnaryOpInstruction;
import pt.up.fe.comp.test.env.OllirTestEnv;

public class AdditionalLogicalPrecedenceOllirExtraTest extends OllirTestEnv {
    private static final String BASE_PATH = "cp2/extensions/ollir/entitiesandops/jmm/";
    private static final String RESOURCES_LOCATION = "test";

    public AdditionalLogicalPrecedenceOllirExtraTest() {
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
    public void testNotBeforeAnd() {
        var method = toOllir("NotBeforeAnd.jmm", "method");

        var not = assertAtLeast(method, UnaryOpInstruction.class, OperationType.LOGICAL_NOT, 1).getFirst();
        var cond = assertInstExists(CondBranchInstruction.class, method).getFirst();

        assertOrder(not, cond, method);
    }

    @Test
    public void testAndBeforeOr() {
        var method = toOllir("AndBeforeOr.jmm", "method");

        assertAtLeast(CondBranchInstruction.class, 2, method);
    }

    @Test
    public void testComparisonBeforeEquality() {
        var method = toOllir("ComparisonBeforeEquality.jmm", "method");

        var lths = assertAtLeast(method, BinaryOpInstruction.class, OperationType.LTH, 2);
        var eq = assertAtLeast(method, BinaryOpInstruction.class, OperationType.EQ, 1).getFirst();

        assertOrder(lths.get(0), eq, method);
        assertOrder(lths.get(1), eq, method);
    }
}