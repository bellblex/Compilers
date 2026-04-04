package extensions.parser.declarations;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.CLASS;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.METHOD;

public class MethodVisibilityParserExtraTest extends JmmTestEnv {

    public MethodVisibilityParserExtraTest() {
        super("", "");
    }

    @Test
    public void testPublicMethodDeclaration() {
        setDescription("Parse a public instance method declaration");
        parseSnippet("public void foo() {}", METHOD);
    }

    @Test
    public void testPackageProtectedMethodDeclaration() {
        setDescription("Parse a method declaration without explicit visibility");
        parseSnippet("void foo() {}", METHOD);
    }

    @Test
    public void testPublicStaticMethodDeclaration() {
        setDescription("Parse a public static method declaration");
        parseSnippet("public static int compute() {}", METHOD);
    }

    @Test
    public void testPackageProtectedStaticMethodDeclaration() {
        setDescription("Parse a package-protected static method declaration");
        parseSnippet("static void helper() {}", METHOD);
    }

    @Test
    public void testMixedMethodVisibilitiesWithParameters() {
        setDescription("Parse methods with different visibilities and parameters in the same class");
        parseSnippet("""
                class A {
                    private void a(int x) {}
                    protected int b(boolean flag) {}
                    public void c() {}
                    static void d(String s) {}
                }""", CLASS);
    }

    @Test
    public void testVisibilityWithoutMethodShouldFail() {
        setDescription("A visibility modifier without a method declaration should produce parse errors");
        parseSnippetWithErrors("private", METHOD);
        parseSnippetWithErrors("protected static", METHOD);
    }
}