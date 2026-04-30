package cp2.extensions.ollir.entitiesandops;

import org.junit.Test;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.OperationType;
import org.specs.comp.ollir.inst.BinaryOpInstruction;
import org.specs.comp.ollir.inst.GetFieldInstruction;
import org.specs.comp.ollir.inst.PutFieldInstruction;
import org.specs.comp.ollir.inst.ReturnInstruction;
import pt.up.fe.comp.test.env.OllirTestEnv;

public class AdditionalPrefixUpdateFieldOllirExtraTest extends OllirTestEnv {
    private static final String BASE_PATH = "cp2/extensions/ollir/entitiesandops/jmm/";
    private static final String RESOURCES_LOCATION = "test";

    public AdditionalPrefixUpdateFieldOllirExtraTest() {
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
    public void testPrefixIncrementFieldReturn() {
        var method = toOllir("PrefixIncrementFieldReturn.jmm", "method");

        var getField = assertInstExists(GetFieldInstruction.class, method).getFirst();
        var add = assertAtLeast(method, BinaryOpInstruction.class, OperationType.ADD, 1).getFirst();
        var putField = assertAtLeast(PutFieldInstruction.class, 2, method).getLast();
        var ret = assertInstExists(ReturnInstruction.class, method).getFirst();

        assertOrder(method, getField, add, putField, ret);
    }

    @Test
    public void testPrefixDecrementFieldStatement() {
        var method = toOllir("PrefixDecrementFieldStatement.jmm", "method");

        var getField = assertInstExists(GetFieldInstruction.class, method).getFirst();
        var sub = assertAtLeast(method, BinaryOpInstruction.class, OperationType.SUB, 1).getFirst();
        var putField = assertAtLeast(PutFieldInstruction.class, 2, method).getLast();
        var ret = assertInstExists(ReturnInstruction.class, method).getFirst();

        assertOrder(method, getField, sub, putField, ret);
    }
}