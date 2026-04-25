package pt.up.fe.comp2026.ast;

/**
 * Characterizes declaration visibility modifiers.
 *
 * This is different from AccessType.
 * AccessType tells where a variable/name comes from: PARAM, LOCAL, FIELD, IMPORT.
 * VisibilityModifier tells whether a method is public/private/protected/default.
 */
public enum VisibilityModifier {
    PUBLIC,
    PRIVATE,
    PROTECTED,
    DEFAULT
}