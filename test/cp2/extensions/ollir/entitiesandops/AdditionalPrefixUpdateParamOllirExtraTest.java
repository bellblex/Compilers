package cp2.extensions.ollir.entitiesandops;

import org.junit.Test;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.OperationType;
import org.specs.comp.ollir.inst.AssignInstruction;
import org.specs.comp.ollir.inst.BinaryOpInstruction;
import org.specs.comp.ollir.inst.ReturnInstruction;
import pt.up.fe.comp.test.env.OllirTestEnv;

public class AdditionalPrefixUpdateParamOllirExtraTest extends OllirTestEnv {
    private static final String BASE_PATH = "cp2/extensions/ollir/entitiesandops/jmm/";
    private static final String RESOURCES_LOCATION = "test";

    public AdditionalPrefixUpdateParamOllirExtraTest() {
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
    public void testPrefixIncrementParamReturn() {
        var method = toOllir("PrefixIncrementParamReturn.jmm", "method");

        var assign = assertInstExists(AssignInstruction.class, method).getFirst();
        var ret = assertInstExists(ReturnInstruction.class, method).getFirst();

        assertTrue("Prefix increment should assign ADD result back to parameter",
                ((BinaryOpInstruction) assign.getRhs()).getOperation().getOpType() == OperationType.ADD);

        assertOrder(method, assign, ret);
    }

    @Test
    public void testPrefixDecrementParamReturn() {
        var method = toOllir("PrefixDecrementParamReturn.jmm", "method");

        var assign = assertInstExists(AssignInstruction.class, method).getFirst();
        var ret = assertInstExists(ReturnInstruction.class, method).getFirst();

        assertTrue("Prefix decrement should assign SUB result back to parameter",
                ((BinaryOpInstruction) assign.getRhs()).getOperation().getOpType() == OperationType.SUB);

        assertOrder(method, assign, ret);
    }

    @Test
    public void testPrefixIncrementParamPrecedence() {
        var method = toOllir("PrefixIncrementParamPrecedence.jmm", "method");

        var incAdd = assertAtLeast(method, BinaryOpInstruction.class, OperationType.ADD, 2).getFirst();
        var finalAdd = assertAtLeast(method, BinaryOpInstruction.class, OperationType.ADD, 2).getLast();
        var ret = assertInstExists(ReturnInstruction.class, method).getFirst();

        assertOrder(method, incAdd, finalAdd, ret);
    }
}