package pt.up.fe.comp2026.optimization.registerallocation;

import org.specs.comp.ollir.ArrayOperand;
import org.specs.comp.ollir.Element;
import org.specs.comp.ollir.Operand;
import org.specs.comp.ollir.inst.AssignInstruction;
import org.specs.comp.ollir.inst.BinaryOpInstruction;
import org.specs.comp.ollir.inst.CallInstruction;
import org.specs.comp.ollir.inst.GetFieldInstruction;
import org.specs.comp.ollir.inst.Instruction;
import org.specs.comp.ollir.inst.OpCondInstruction;
import org.specs.comp.ollir.inst.PutFieldInstruction;
import org.specs.comp.ollir.inst.ReturnInstruction;
import org.specs.comp.ollir.inst.SingleOpCondInstruction;
import org.specs.comp.ollir.inst.SingleOpInstruction;
import org.specs.comp.ollir.inst.UnaryOpInstruction;

import java.util.HashSet;
import java.util.Set;

public class OllirUseDefUtils {

    private final Set<String> allocatableLocals;

    public OllirUseDefUtils(Set<String> allocatableLocals) {
        this.allocatableLocals = allocatableLocals;
    }

    public Set<String> getUse(Instruction instruction) {
        var use = new HashSet<String>();

        switch (instruction.getInstType()) {
            case ASSIGN -> collectAssignUses((AssignInstruction) instruction, use);
            case CALL -> collectCallUses((CallInstruction) instruction, use);
            case RETURN -> collectReturnUses((ReturnInstruction) instruction, use);
            case BRANCH -> collectBranchUses(instruction, use);
            case UNARYOPER -> collectUnaryUses((UnaryOpInstruction) instruction, use);
            case BINARYOPER -> collectBinaryUses((BinaryOpInstruction) instruction, use);
            case NOPER -> collectSingleOpUses((SingleOpInstruction) instruction, use);
            case PUTFIELD -> collectPutFieldUses((PutFieldInstruction) instruction, use);
            case GETFIELD -> collectGetFieldUses((GetFieldInstruction) instruction, use);
            case GOTO, LDC -> {
                // No allocatable local use.
            }
        }

        return use;
    }

    public Set<String> getDef(Instruction instruction) {
        var def = new HashSet<String>();

        if (!(instruction instanceof AssignInstruction assignInstruction)) {
            return def;
        }

        var dest = assignInstruction.getDest();

        if (dest instanceof Operand operand && !(dest instanceof ArrayOperand)) {
            addOperand(operand, def);
        }

        return def;
    }

    private void collectAssignUses(AssignInstruction instruction, Set<String> use) {
        var dest = instruction.getDest();

        if (dest instanceof ArrayOperand arrayOperand) {
            addOperand(arrayOperand, use);

            for (var index : arrayOperand.getIndexOperands()) {
                collectElement(index, use);
            }
        }

        collectInstructionUses(instruction.getRhs(), use);
    }

    private void collectInstructionUses(Instruction instruction, Set<String> use) {
        switch (instruction.getInstType()) {
            case ASSIGN -> collectAssignUses((AssignInstruction) instruction, use);
            case CALL -> collectCallUses((CallInstruction) instruction, use);
            case RETURN -> collectReturnUses((ReturnInstruction) instruction, use);
            case BRANCH -> collectBranchUses(instruction, use);
            case UNARYOPER -> collectUnaryUses((UnaryOpInstruction) instruction, use);
            case BINARYOPER -> collectBinaryUses((BinaryOpInstruction) instruction, use);
            case NOPER -> collectSingleOpUses((SingleOpInstruction) instruction, use);
            case PUTFIELD -> collectPutFieldUses((PutFieldInstruction) instruction, use);
            case GETFIELD -> collectGetFieldUses((GetFieldInstruction) instruction, use);
            case GOTO, LDC -> {
            }
        }
    }

    private void collectCallUses(CallInstruction instruction, Set<String> use) {
        collectElement(instruction.getCaller(), use);

        /*
         * Method name can also be represented as an Element.
         * Usually it is a literal/string element, but collecting it is harmless.
         */
        instruction.getMethodNameTry().ifPresent(methodName -> collectElement(methodName, use));

        for (var argument : instruction.getArguments()) {
            collectElement(argument, use);
        }
    }

    private void collectReturnUses(ReturnInstruction instruction, Set<String> use) {
        instruction.getOperand().ifPresent(operand -> collectElement(operand, use));
    }

    private void collectBranchUses(Instruction instruction, Set<String> use) {
        if (instruction instanceof OpCondInstruction opCondInstruction) {
            collectInstructionUses(opCondInstruction.getCondition(), use);
            return;
        }

        if (instruction instanceof SingleOpCondInstruction singleOpCondInstruction) {
            collectInstructionUses(singleOpCondInstruction.getCondition(), use);
        }
    }

    private void collectPutFieldUses(PutFieldInstruction instruction, Set<String> use) {
        collectElement(instruction.getObject(), use);
        collectElement(instruction.getField(), use);
        collectElement(instruction.getValue(), use);
    }

    private void collectGetFieldUses(GetFieldInstruction instruction, Set<String> use) {
        collectElement(instruction.getObject(), use);
        collectElement(instruction.getField(), use);
    }

    private void collectUnaryUses(UnaryOpInstruction instruction, Set<String> use) {
        collectElement(instruction.getOperand(), use);
    }

    private void collectBinaryUses(BinaryOpInstruction instruction, Set<String> use) {
        collectElement(instruction.getLeftOperand(), use);
        collectElement(instruction.getRightOperand(), use);
    }

    private void collectSingleOpUses(SingleOpInstruction instruction, Set<String> use) {
        collectElement(instruction.getSingleOperand(), use);
    }

    private void collectElement(Element element, Set<String> use) {
        if (element == null || element.isLiteral()) {
            return;
        }

        if (element instanceof ArrayOperand arrayOperand) {
            addOperand(arrayOperand, use);

            for (var index : arrayOperand.getIndexOperands()) {
                collectElement(index, use);
            }

            return;
        }

        if (element instanceof Operand operand) {
            addOperand(operand, use);
        }
    }

    private void addOperand(Operand operand, Set<String> set) {
        var name = operand.getName();

        if (allocatableLocals.contains(name)) {
            set.add(name);
        }
    }
}