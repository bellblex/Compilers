package cp2.extensions.ollir.entitiesandops;

import org.junit.Test;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.OperationType;
import org.specs.comp.ollir.inst.AssignInstruction;
import org.specs.comp.ollir.inst.BinaryOpInstruction;
import org.specs.comp.ollir.inst.ReturnInstruction;
import pt.up.fe.comp.test.env.OllirTestEnv;

public class AdditionalPrefixUpdateOllirExtraTest extends OllirTestEnv {
    private static final String BASE_PATH = "cp2/extensions/ollir/entitiesandops/jmm/";
    private static final String RESOURCES_LOCATION = "test";

    public AdditionalPrefixUpdateOllirExtraTest() {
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
    public void testPrefixIncrement() {
        var method = toOllir("PrefixIncrementSimple.jmm", "method");

        var add = assertAtLeast(method, BinaryOpInstruction.class, OperationType.ADD, 1).getFirst();
        var assigns = assertAtLeast(AssignInstruction.class, 2, method);
        var ret = assertInstExists(ReturnInstruction.class, method).getFirst();

        assertOrder(add, ret, method);
        assertOrder(assigns.getLast(), ret, method);
    }

    @Test
    public void testPrefixDecrement() {
        var method = toOllir("PrefixDecrementSimple.jmm", "method");

        var sub = assertAtLeast(method, BinaryOpInstruction.class, OperationType.SUB, 1).getFirst();
        var assigns = assertAtLeast(AssignInstruction.class, 2, method);
        var ret = assertInstExists(ReturnInstruction.class, method).getFirst();

        assertOrder(sub, ret, method);
        assertOrder(assigns.getLast(), ret, method);
    }

    @Test
    public void testPrefixIncrementPrecedence() {
        var method = toOllir("PrefixIncrementPrecedence.jmm", "method");

        var add = assertAtLeast(method, BinaryOpInstruction.class, OperationType.ADD, 1).getFirst();
        var mul = assertAtLeast(method, BinaryOpInstruction.class, OperationType.MUL, 1).getFirst();

        assertOrder(add, mul, method);
    }
}