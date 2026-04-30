package cp2.extensions.ollir.entitiesandops;

import org.junit.Test;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.OperationType;
import org.specs.comp.ollir.inst.BinaryOpInstruction;
import org.specs.comp.ollir.inst.ReturnInstruction;
import pt.up.fe.comp.test.env.OllirTestEnv;

public class AdditionalUnaryArithmeticOllirExtraTest extends OllirTestEnv {
    private static final String BASE_PATH = "cp2/extensions/ollir/entitiesandops/jmm/";
    private static final String RESOURCES_LOCATION = "test";

    public AdditionalUnaryArithmeticOllirExtraTest() {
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
    public void testUnaryPlus() {
        var method = toOllir("UnaryPlusSimple.jmm", "method");

        assertInstExists(ReturnInstruction.class, method);
    }

    @Test
    public void testUnaryMinus() {
        var method = toOllir("UnaryMinusSimple.jmm", "method");

        assertAtLeast(method, BinaryOpInstruction.class, OperationType.SUB, 1);
    }

    @Test
    public void testUnaryMinusPrecedence() {
        var method = toOllir("UnaryMinusPrecedence.jmm", "method");

        var sub = assertAtLeast(method, BinaryOpInstruction.class, OperationType.SUB, 1).getFirst();
        var mul = assertAtLeast(method, BinaryOpInstruction.class, OperationType.MUL, 1).getFirst();

        assertOrder(sub, mul, method);
    }
}