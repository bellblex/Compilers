package extensions.parser.declarations;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.CLASS;

public class FieldInitializerParserExtraTest extends JmmTestEnv {

    public FieldInitializerParserExtraTest() {
        super("", "");
    }

    @Test
    public void testFieldInitializerUnaryExpression() {
        setDescription("Field initializer with unary expression should parse");
        parseSnippet("""
                class A {
                    boolean b = !flag;
                }""", CLASS);
    }

    @Test
    public void testFieldInitializerParenthesizedExpression() {
        setDescription("Field initializer with parenthesized expression should parse");
        parseSnippet("""
                class A {
                    int a = (1 + 2) * 3;
                }""", CLASS);
    }

    @Test
    public void testFieldInitializerArrayAccessExpression() {
        setDescription("Field initializer with array access expression should parse");
        parseSnippet("""
                class A {
                    int a = values[0];
                }""", CLASS);
    }

    @Test
    public void testMultipleFieldsWithInitializers() {
        setDescription("Multiple fields with initializers mixed with methods should parse");
        parseSnippet("""
                class A {
                    int a = 1;
                    boolean b = true;
                    void foo() {}
                    String s = new String();
                }""", CLASS);
    }

    @Test
    public void testFieldInitializerMissingSemicolon() {
        setDescription("Field initializer without semicolon should produce parse errors");
        parseSnippetWithErrors("""
                class A {
                    int a = 1
                }""", CLASS);
    }

    @Test
    public void testFieldInitializerMissingRightHandSideWithMethodAfter() {
        setDescription("Malformed field initializer followed by a method should produce parse errors");
        parseSnippetWithErrors("""
                class A {
                    int a = ;
                    void foo() {}
                }""", CLASS);
    }
}