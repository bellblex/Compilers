package pt.up.fe.comp2026.symboltable;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.Signature;
import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.reflection.Importer;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class JmmSymbolTable extends AJmmSymbolTable {

    private final List<String> imports;
    private final String classQualifiedName;
    private final String superQualifiedName;
    private final Map<String, Symbol> fields;
    private final Map<Signature, MethodSymbol> methods;


    // TODO: Check if some uses of importNames can be replaced with getDeclaredClasses()
    private final Set<String> importNames;

    private final Map<String, Object> attrs;

    public JmmSymbolTable(List<String> imports, String classQualifiedName,
                          String superQualifiedNameName, List<Symbol> fields,
                          List<MethodSymbol> methods,
                          Importer importer) {
        super(importer);
        this.imports = imports;
        this.classQualifiedName = classQualifiedName;
        this.superQualifiedName = superQualifiedNameName;

        this.fields = new LinkedHashMap<>();
        for (var field : fields) {
            this.fields.putIfAbsent(field.name(), field);
        }

        this.methods = new LinkedHashMap<>();
        for (var method : methods) {
            this.methods.putIfAbsent(method.signature(), method);
        }

        this.importNames = calcImportNames(imports);
        this.attrs = new HashMap<>();
    }

    private Set<String> calcImportNames(List<String> imports) {
        return imports.stream()
                .map(s -> s.split("\\."))
                .map(sarray -> sarray[sarray.length - 1])
                .collect(Collectors.toSet());
    }

    @Override
    public String getFullyQualifiedName() {
        return this.classQualifiedName;
    }

    @Override
    public String getSuperFullyQualifiedName() {
        return this.superQualifiedName;
    }

    /**
     * Represents available class names. Corresponds to the names of the imports + current class
     */
    public Set<String> getDeclaredClasses() {
        var declaredClasses = new HashSet<>(importNames);
        declaredClasses.add(this.getClassName());
        return declaredClasses;
    }


    /**
     * @return the set of valid import class names (only the last name, not the fully qualified names)
     */
    public Set<String> getImportNames() {
        return importNames;
    }

    @Override
    public List<String> getImports() {
        return imports;
    }


    @Override
    public List<Symbol> getFields() {
        return fields.values().stream().toList();
    }

    @Override
    public List<MethodSymbol> getMethods() {
        return methods.values().stream().toList();
    }

    @Override
    public List<MethodSymbol> getMethods(String name) {
        return methods.values().stream().filter(m -> m.name().equals(name)).toList();
    }

    @Override
    public Optional<MethodSymbol> getMethod(Signature signature) {
        return Optional.ofNullable(methods.getOrDefault(signature, null));
    }

    @Override
    public Optional<Symbol> getField(String name) {
        return Optional.ofNullable(fields.getOrDefault(name, null));
    }

    @Override
    public Optional<String> getImportedFullyQualifiedName(String simpleName) {
        var dotName = "." + simpleName;
        return imports.stream().filter(i -> i.equals(simpleName) || i.endsWith(dotName)).findFirst();
    }

    @Override
    public String toString() {
        return print();
    }

    @Override
    public Collection<String> getAttributes() {
        return attrs.keySet();
    }

    @Override
    public Object getObject(String attribute) {
        var value = attrs.get(attribute);

        SpecsCheck.checkNotNull(value, () -> "SymbolTable does not contain attribute '" + attribute + "'");

        return value;
    }

    @Override
    public Object putObject(String attribute, Object value) {
        return attrs.put(attribute, value);
    }

    public Optional<SymbolTable> getImportedSymbolTable(String className) {
        // Already fully qualified
        if (className.contains(".")) {
            return importer.getSymbolTableOf(className);
        }
        //try to get fully qualified name
        var fullyQualifiedName = this.getImportedFullyQualifiedName(className);
        if (fullyQualifiedName.isPresent()) {
            return this.importer.getSymbolTableOf(fullyQualifiedName.get());
        }
        //see if implicit import works
        return this.importer.tryImplicitImport(className);
    }

    public boolean isImplicitImport(String className) {
        return importer.isImplicitImport(className);
    }

    public Optional<SymbolTable> getImplicitImport(String className) {
        return this.importer.tryImplicitImport(className);
    }

}
