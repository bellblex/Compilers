package pt.up.fe.comp2026.optimization.ollir;

import org.specs.comp.ollir.Element;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.Operand;
import org.specs.comp.ollir.OperationType;
import org.specs.comp.ollir.inst.AssignInstruction;
import org.specs.comp.ollir.inst.CondBranchInstruction;
import org.specs.comp.ollir.inst.OpCondInstruction;
import org.specs.comp.ollir.inst.OpInstruction;
import org.specs.comp.ollir.inst.SingleOpCondInstruction;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2026.optimization.registerallocation.OllirUseDefUtils;

import java.util.ArrayList;
import java.util.Set;

/**
 * Removes avoidable boolean temporaries immediately used by a conditional branch.
 *
 * This pass is intentionally separate from register allocation.
 * Register allocation should only color the OLLIR it receives.
 */
public class OllirConditionTempElimination {

    private boolean changed;

    public boolean optimize(OllirResult ollirResult) {
        changed = false;

        var classUnit = ollirResult.getOllirClass();

        for (var method : classUnit.getMethods()) {
            if (method.isConstructMethod()) {
                continue;
            }

            optimizeMethod(method);
        }

        if (changed) {
            classUnit.buildCFGs();
            classUnit.buildVarTables();
        }

        return changed;
    }

    public boolean hasChanged() {
        return changed;
    }

    private void optimizeMethod(Method method) {
        boolean changedThisPass;

        do {
            changedThisPass = false;

            var instructions = new ArrayList<>(method.getInstructions());

            for (int i = 1; i < instructions.size(); i++) {
                var previous = instructions.get(i - 1);
                var current = instructions.get(i);

                if (!(previous instanceof AssignInstruction assignInstruction)) {
                    continue;
                }

                if (!(current instanceof SingleOpCondInstruction branchInstruction)) {
                    continue;
                }

                if (!tryRemoveConditionTemp(method, assignInstruction, branchInstruction)) {
                    continue;
                }

                changed = true;
                changedThisPass = true;
                break;
            }

        } while (changedThisPass);
    }

    private boolean tryRemoveConditionTemp(
            Method method,
            AssignInstruction assignInstruction,
            SingleOpCondInstruction branchInstruction
    ) {
        var tempName = getAssignedVariable(assignInstruction);

        if (tempName == null) {
            return false;
        }

        if (!isBranchOnVariable(branchInstruction, tempName)) {
            return false;
        }

        if (!(assignInstruction.getRhs() instanceof OpInstruction conditionInstruction)) {
            return false;
        }

        if (!isSafeBranchCondition(conditionInstruction)) {
            return false;
        }

        if (!hasSingleDefinitionAndUse(method, tempName)) {
            return false;
        }

        replaceAssignAndBranchWithDirectBranch(
                method,
                assignInstruction,
                branchInstruction,
                conditionInstruction
        );

        return true;
    }

    private String getAssignedVariable(AssignInstruction assignInstruction) {
        var dest = assignInstruction.getDest();

        if (!(dest instanceof Operand operand)) {
            return null;
        }

        return operand.getName();
    }

    private boolean isBranchOnVariable(SingleOpCondInstruction branchInstruction, String variableName) {
        Element conditionOperand = branchInstruction.getCondition().getSingleOperand();

        if (!(conditionOperand instanceof Operand operand)) {
            return false;
        }

        return operand.getName().equals(variableName);
    }

    private boolean isSafeBranchCondition(OpInstruction conditionInstruction) {
        var operation = conditionInstruction.getOperation().getOpType();

        return operation.isConditional()
                || operation == OperationType.LOGICAL_AND
                || operation == OperationType.LOGICAL_OR
                || operation == OperationType.LOGICAL_NOT;
    }

    private boolean hasSingleDefinitionAndUse(Method method, String variableName) {
        var useDef = new OllirUseDefUtils(Set.of(variableName));

        var definitions = 0;
        var uses = 0;

        for (var instruction : method.getInstructions()) {
            if (useDef.getDef(instruction).contains(variableName)) {
                definitions++;
            }

            if (useDef.getUse(instruction).contains(variableName)) {
                uses++;
            }
        }

        return definitions == 1 && uses == 1;
    }

    private void replaceAssignAndBranchWithDirectBranch(
            Method method,
            AssignInstruction assignInstruction,
            SingleOpCondInstruction branchInstruction,
            OpInstruction conditionInstruction
    ) {
        /*
         * The condition instruction is currently the RHS child of the assignment.
         * Detach it so it can become the child of the new branch instruction.
         */
        conditionInstruction.detach();

        var newBranch = new OpCondInstruction(conditionInstruction);
        newBranch.setLabel(branchInstruction.getLabel());

        redirectLabels(method, assignInstruction, branchInstruction, newBranch);

        var children = method.getChildrenMutable();

        var assignIndex = children.indexOf(assignInstruction);
        var branchIndex = children.indexOf(branchInstruction);

        if (assignIndex < 0 || branchIndex < 0) {
            throw new RuntimeException("Could not find condition-temp pattern instructions in method children");
        }

        method.setChild(branchIndex, newBranch);
        method.removeChild(assignIndex);
    }

    private void redirectLabels(
            Method method,
            AssignInstruction assignInstruction,
            CondBranchInstruction branchInstruction,
            CondBranchInstruction newBranch
    ) {
        for (var entry : method.getLabels().entrySet()) {
            if (entry.getValue() == assignInstruction || entry.getValue() == branchInstruction) {
                entry.setValue(newBranch);
            }
        }

        method.clearLabelsMap();
    }
}