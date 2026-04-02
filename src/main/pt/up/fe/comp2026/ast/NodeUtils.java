package pt.up.fe.comp2026.ast;

import pt.up.fe.comp.jmm.ast.JmmNode;

public class NodeUtils {

    public static int getLine(JmmNode node) {
        return getIntegerAttribute(node, "lineStart", "-1");
    }

    public static int getColumn(JmmNode node) {
        return getIntegerAttribute(node, "colStart", "-1");
    }

    public static int getIntegerAttribute(JmmNode node, String attribute, String defaultVal) {
        String value = node.getOptional(attribute).orElse(defaultVal);
        return Integer.parseInt(value);
    }

    public static boolean getBooleanAttribute(JmmNode node, String attribute, String defaultVal) {
        String value = node.getOptional(attribute).orElse(defaultVal);
        return Boolean.parseBoolean(value);
    }

    public static int getRepeatedAttributeCount(JmmNode node, String attribute) {
        try {
            return node.getObjectAsList(attribute, String.class).size();
        } catch (Exception e) {
            return node.getOptional(attribute).isPresent() ? 1 : 0;
        }
    }
}