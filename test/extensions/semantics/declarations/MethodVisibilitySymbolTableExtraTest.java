package extensions.semantics.declarations;

import org.junit.Test;
import pt.up.fe.comp.jmm.analysis.table.Visibility;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class MethodVisibilitySymbolTableExtraTest extends JmmTestEnv {

    public MethodVisibilitySymbolTableExtraTest() {
        super("", "");
    }

    @Test
    public void testPackageProtectedMethodDeclaration() {
        setDescription("A method without an explicit visibility modifier should be package-protected");
        var res = symbolTableFromSnippet("""
                package x;
                class A {
                    void foo() {}
                }""", false);

        var methods = res.getSymbolTable().getMethods("foo");
        assertEquals("Number of methods should be 1", 1, methods.size());
        assertEquals("Method should be package-protected", Visibility.PACKAGE_PROTECTED, methods.getFirst().visibility());
    }

    @Test
    public void testPublicMethodDeclaration() {
        setDescription("A public method should keep public visibility in the symbol table");
        var res = symbolTableFromSnippet("""
                package x;
                class A {
                    public int bar() {}
                }""", false);

        var methods = res.getSymbolTable().getMethods("bar");
        assertEquals("Number of methods should be 1", 1, methods.size());
        assertEquals("Method should be public", Visibility.PUBLIC, methods.getFirst().visibility());
    }

    @Test
    public void testPrivateStaticMethodDeclaration() {
        setDescription("A private static method should keep private visibility in the symbol table");
        var res = symbolTableFromSnippet("""
                package x;
                class A {
                    private static void baz() {}
                }""", false);

        var methods = res.getSymbolTable().getMethods("baz");
        assertEquals("Number of methods should be 1", 1, methods.size());
        var method = methods.getFirst();
        assertEquals("Method should be private", Visibility.PRIVATE, method.visibility());
        assertTrue("Method should be static", method.isStatic());
    }

    @Test
    public void testMixedMethodVisibilities() {
        setDescription("Multiple methods with different visibilities should all be correctly stored");
        var res = symbolTableFromSnippet("""
                package x;
                class A {
                    public void pub() {}
                    private void pri() {}
                    protected void pro() {}
                    void pkg() {}
                }""", false);

        var st = res.getSymbolTable();

        assertEquals("Public method should be public",
                Visibility.PUBLIC, st.getMethods("pub").getFirst().visibility());
        assertEquals("Private method should be private",
                Visibility.PRIVATE, st.getMethods("pri").getFirst().visibility());
        assertEquals("Protected method should be protected",
                Visibility.PROTECTED, st.getMethods("pro").getFirst().visibility());
        assertEquals("Package method should be package-protected",
                Visibility.PACKAGE_PROTECTED, st.getMethods("pkg").getFirst().visibility());
    }
}