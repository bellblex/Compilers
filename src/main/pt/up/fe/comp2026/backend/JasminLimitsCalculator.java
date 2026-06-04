package pt.up.fe.comp2026.backend;

import org.specs.comp.ollir.Method;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

public final class JasminLimitsCalculator {

    private JasminLimitsCalculator() {
        // Utility class
    }

    public static int calculateLocalsLimit(Method method) {
        var maxRegister = -1;

        for (var descriptor : method.getVarTable().values()) {
            var register = descriptor.getVirtualReg();

            if (register > maxRegister) {
                maxRegister = register;
            }
        }

        return maxRegister + 1;
    }

    public static int calculateStackLimit(String methodBody) {
        var instructions = new ArrayList<String>();
        var labels = new HashMap<String, Integer>();

        collectInstructionsAndLabels(methodBody, instructions, labels);

        if (instructions.isEmpty()) {
            return 0;
        }

        var stackAtInstruction = new int[instructions.size()];
        Arrays.fill(stackAtInstruction, -1);

        var worklist = new ArrayDeque<Integer>();
        stackAtInstruction[0] = 0;
        worklist.add(0);

        var maxStack = 0;

        while (!worklist.isEmpty()) {
            var index = worklist.remove();
            var stackBefore = stackAtInstruction[index];
            var instruction = instructions.get(index);

            var stackAfter = stackBefore + getStackEffect(instruction);

            if (stackAfter < 0) {
                stackAfter = 0;
            }

            maxStack = Math.max(maxStack, stackBefore);
            maxStack = Math.max(maxStack, stackAfter);

            for (var successor : getSuccessors(index, instruction, instructions.size(), labels)) {
                if (successor < 0 || successor >= instructions.size()) {
                    continue;
                }

                if (stackAtInstruction[successor] == -1) {
                    stackAtInstruction[successor] = stackAfter;
                    worklist.add(successor);
                }
            }
        }

        return maxStack;
    }

    private static void collectInstructionsAndLabels(
            String methodBody,
            List<String> instructions,
            HashMap<String, Integer> labels) {

        for (var rawLine : methodBody.lines().toList()) {
            var line = cleanLine(rawLine);

            if (line.isEmpty()) {
                continue;
            }

            if (line.endsWith(":")) {
                var label = line.substring(0, line.length() - 1);
                labels.put(label, instructions.size());
                continue;
            }

            instructions.add(line);
        }
    }

    private static String cleanLine(String rawLine) {
        var line = rawLine.strip();

        if (line.startsWith(";")) {
            return "";
        }

        var commentIndex = line.indexOf(';');
        if (commentIndex >= 0) {
            line = line.substring(0, commentIndex).strip();
        }

        return line;
    }

    private static List<Integer> getSuccessors(
            int index,
            String instruction,
            int instructionCount,
            HashMap<String, Integer> labels) {

        var successors = new ArrayList<Integer>();

        if (isReturnInstruction(instruction) || instruction.equals("athrow")) {
            return successors;
        }

        if (instruction.startsWith("goto ")) {
            addLabelSuccessor(successors, instruction, labels);
            return successors;
        }

        if (isBranchInstruction(instruction)) {
            addLabelSuccessor(successors, instruction, labels);

            if (index + 1 < instructionCount) {
                successors.add(index + 1);
            }

            return successors;
        }

        if (index + 1 < instructionCount) {
            successors.add(index + 1);
        }

        return successors;
    }

    private static void addLabelSuccessor(
            List<Integer> successors,
            String instruction,
            HashMap<String, Integer> labels) {

        var parts = instruction.split("\\s+");

        if (parts.length < 2) {
            return;
        }

        var label = parts[parts.length - 1];
        var target = labels.get(label);

        if (target != null) {
            successors.add(target);
        }
    }

    private static boolean isBranchInstruction(String instruction) {
        return instruction.startsWith("if");
    }

    private static boolean isReturnInstruction(String instruction) {
        return instruction.equals("return")
                || instruction.equals("ireturn")
                || instruction.equals("areturn")
                || instruction.equals("freturn")
                || instruction.equals("lreturn")
                || instruction.equals("dreturn");
    }

    private static int getStackEffect(String instruction) {
        if (instruction.startsWith("iconst_")
                || instruction.startsWith("bipush ")
                || instruction.startsWith("sipush ")
                || instruction.startsWith("ldc ")
                || instruction.startsWith("new ")) {
            return 1;
        }

        if (instruction.equals("dup")) {
            return 1;
        }

        if (instruction.equals("pop")) {
            return -1;
        }

        if (instruction.startsWith("iload") || instruction.startsWith("aload")) {
            return 1;
        }

        if (instruction.startsWith("istore") || instruction.startsWith("astore")) {
            return -1;
        }

        if (instruction.startsWith("iinc ")) {
            return 0;
        }

        if (instruction.equals("iadd")
                || instruction.equals("isub")
                || instruction.equals("imul")
                || instruction.equals("idiv")
                || instruction.equals("irem")
                || instruction.equals("iand")
                || instruction.equals("ior")
                || instruction.equals("ixor")) {
            return -1;
        }

        if (instruction.equals("iaload")
                || instruction.equals("aaload")
                || instruction.equals("baload")) {
            return -1;
        }

        if (instruction.equals("iastore")
                || instruction.equals("aastore")
                || instruction.equals("bastore")) {
            return -3;
        }

        if (instruction.equals("arraylength")
                || instruction.startsWith("newarray ")
                || instruction.startsWith("anewarray ")
                || instruction.startsWith("checkcast ")
                || instruction.startsWith("instanceof ")) {
            return 0;
        }

        if (instruction.startsWith("multianewarray ")) {
            return getMultiANewArrayStackEffect(instruction);
        }

        if (instruction.startsWith("getfield ")) {
            return 0;
        }

        if (instruction.startsWith("putfield ")) {
            return -2;
        }

        if (instruction.startsWith("getstatic ")) {
            return getFieldDescriptorSlotCount(instruction);
        }

        if (instruction.startsWith("putstatic ")) {
            return -getFieldDescriptorSlotCount(instruction);
        }

        if (instruction.startsWith("if_icmp")
                || instruction.startsWith("if_acmp")) {
            return -2;
        }

        if (instruction.startsWith("ifeq ")
                || instruction.startsWith("ifne ")
                || instruction.startsWith("iflt ")
                || instruction.startsWith("ifle ")
                || instruction.startsWith("ifgt ")
                || instruction.startsWith("ifge ")
                || instruction.startsWith("ifnull ")
                || instruction.startsWith("ifnonnull ")) {
            return -1;
        }

        if (instruction.startsWith("goto ")) {
            return 0;
        }

        if (instruction.startsWith("invokestatic ")) {
            return getInvokeStackEffect(instruction, false);
        }

        if (instruction.startsWith("invokevirtual ")
                || instruction.startsWith("invokespecial ")
                || instruction.startsWith("invokeinterface ")) {
            return getInvokeStackEffect(instruction, true);
        }

        if (instruction.equals("ireturn")
                || instruction.equals("areturn")
                || instruction.equals("freturn")) {
            return -1;
        }

        if (instruction.equals("lreturn")
                || instruction.equals("dreturn")) {
            return -2;
        }

        if (instruction.equals("return")) {
            return 0;
        }

        return 0;
    }

    private static int getMultiANewArrayStackEffect(String instruction) {
        var parts = instruction.split("\\s+");

        if (parts.length < 3) {
            return 0;
        }

        try {
            var dimensions = Integer.parseInt(parts[2]);
            return 1 - dimensions;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static int getFieldDescriptorSlotCount(String instruction) {
        var parts = instruction.split("\\s+");

        if (parts.length == 0) {
            return 1;
        }

        var descriptor = parts[parts.length - 1];
        return getTypeSlotCount(descriptor, 0).slots();
    }

    private static int getInvokeStackEffect(String instruction, boolean hasReceiver) {
        var descriptorStart = instruction.indexOf('(');
        var descriptorEnd = instruction.indexOf(')', descriptorStart);

        if (descriptorStart < 0 || descriptorEnd < 0) {
            return 0;
        }

        var argsDescriptor = instruction.substring(descriptorStart + 1, descriptorEnd);
        var returnDescriptor = instruction.substring(descriptorEnd + 1);

        var argumentSlots = countArgumentSlots(argsDescriptor);
        var returnSlots = returnDescriptor.equals("V") ? 0 : getTypeSlotCount(returnDescriptor, 0).slots();

        return returnSlots - argumentSlots - (hasReceiver ? 1 : 0);
    }

    private static int countArgumentSlots(String argsDescriptor) {
        var slots = 0;

        for (int index = 0; index < argsDescriptor.length(); ) {
            var result = getTypeSlotCount(argsDescriptor, index);
            slots += result.slots();
            index = result.nextIndex();
        }

        return slots;
    }

    private static TypeReadResult getTypeSlotCount(String descriptor, int startIndex) {
        var index = startIndex;

        while (index < descriptor.length() && descriptor.charAt(index) == '[') {
            index++;
        }

        if (index >= descriptor.length()) {
            return new TypeReadResult(0, descriptor.length());
        }

        var type = descriptor.charAt(index);

        if (type == 'L') {
            var endIndex = descriptor.indexOf(';', index);

            if (endIndex < 0) {
                return new TypeReadResult(1, descriptor.length());
            }

            return new TypeReadResult(1, endIndex + 1);
        }

        if (type == 'J' || type == 'D') {
            return new TypeReadResult(2, index + 1);
        }

        return new TypeReadResult(1, index + 1);
    }

    private record TypeReadResult(int slots, int nextIndex) {
    }
}