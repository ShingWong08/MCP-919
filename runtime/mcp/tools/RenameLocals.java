import com.sun.source.tree.AssignmentTree;
import com.sun.source.tree.BlockTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.ForLoopTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.ParenthesizedTree;
import com.sun.source.tree.StatementTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.TypeCastTree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;
import com.sun.tools.javac.tree.JCTree;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

/**
 * Gives readable names to the local variables Vineflower named after their type (i, d0, flag,
 * itemstack) and to the parameters no mapping names (p_1234_1_). javac reads and checks the
 * whole source tree first, so every name is resolved exactly as the compiler resolves it. A
 * variable only gets a name that nothing else in its method uses, not even a field a nested
 * class inherits, so no reference can change what it points to.
 *
 * Run: java --add-exports jdk.compiler/com.sun.tools.javac.tree=ALL-UNNAMED
 *      RenameLocals.java <source folder> <classpath>
 */
public final class RenameLocals {

    // What Vineflower's JAD-style naming calls a primitive or a String it knows nothing
    // about: i, j, k, l, i1, d0, f1, s, b0, c0, flag, flag1.
    private static final Pattern TYPE_ONLY_NAME = Pattern.compile("[a-z]\\d*|flag\\d*");
    // Parameters no mapping names, and locals MCInjector left: p_1234_1_, p_i1234_1_, lvt_5_1_.
    private static final Pattern SRG_NAME = Pattern.compile("p_i?\\d+_\\d+_|lvt_\\d+_\\d+_");
    // Parameter names that say nothing: those of class files without debug information
    // (arg0, var1, par1) and Vineflower's own. x, y and z are coordinates, so they count.
    private static final Pattern MEANINGLESS_NAME =
        Pattern.compile("(?:arg|var|par|p)\\d+|[a-wA-W]\\d*|flag\\d*|" + SRG_NAME.pattern());
    private static final Pattern TRAILING_DIGITS = Pattern.compile("\\d+$");
    // getMaxHealth() -> maxHealth.
    private static final Pattern GETTER = Pattern.compile("get([A-Z]\\w*)");
    // What a getter's name says after its first preposition is where the value comes from,
    // not what it is: getEntitiesWithinAABBExcludingEntity -> entities. Each part is a whole
    // camel-case word, so getInteger stays whole. Short ones like In are left out: they are
    // part of names such as getMaxInPortalTime.
    private static final Pattern BEFORE_PREPOSITION = Pattern.compile(
        "((?:[A-Z][a-z0-9]*)+?)(?:With|Within|Without|From|For|By|Excluding|Including)"
        + "(?=[A-Z]|$).*");
    // Parameters of math helpers only say where an argument goes: abs_max(x, y) would call
    // a z distance y.
    private static final String MATH_HELPER = "net.minecraft.util.MathHelper";
    // A boolean keeps the question as its name: isRemote() -> isRemote.
    private static final Pattern PREDICATE = Pattern.compile("(?:is|has|can|should)[A-Z]\\w*");
    // IBlockState -> BlockState; IOException keeps its I, which starts an acronym.
    private static final Pattern INTERFACE_PREFIX = Pattern.compile("I([A-Z][a-z]\\w*)");
    // EnumFacing -> Facing: Minecraft prefixes its enums.
    private static final Pattern ENUM_PREFIX = Pattern.compile("Enum([A-Z]\\w*)");
    // The capitals that lowerCamel turns lower case: "NBT" of NBTTagCompound, "B" of BlockPos.
    private static final Pattern LEADING_CAPITALS =
        Pattern.compile("^[A-Z]+(?=[A-Z][a-z]|\\d|$)|^[A-Z]");
    private static final Set<String> JAVA_KEYWORDS = Set.of(
        "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class",
        "const", "continue", "default", "do", "double", "else", "enum", "extends", "final",
        "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int",
        "interface", "long", "native", "new", "package", "private", "protected", "public",
        "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this",
        "throw", "throws", "transient", "try", "void", "volatile", "while", "true", "false",
        "null", "var", "record", "yield", "_");
    private static final Set<ElementKind> LOCAL_KINDS = Set.of(
        ElementKind.LOCAL_VARIABLE, ElementKind.EXCEPTION_PARAMETER,
        ElementKind.RESOURCE_VARIABLE, ElementKind.PARAMETER);
    // Shown when javac rejects the sources; the first few errors say what is wrong.
    private static final int MAX_ERRORS_SHOWN = 20;

    private final Trees trees;
    private final Elements elements;
    private final Map<String, Integer> counts = new LinkedHashMap<>();

    /**
     * One variable that may be renamed, with what its name can be built from.
     *
     * Parameters:
     *     Mandatory:
     *         - tree (VariableTree): Its declaration.
     *         - element (Element): What javac resolved it to.
     *         - assignedName (String): A name from the value it starts with, or null.
     *         - isLoopCounter (boolean): It counts a for loop.
     */
    private record Variable(
        VariableTree tree,
        Element element,
        String assignedName,
        boolean isLoopCounter
    ) {
    }

    /**
     * Keep the analysed compiler state that every file's renaming reads.
     *
     * Parameters:
     *     Mandatory:
     *         - trees (Trees): Elements and positions of the parsed trees.
     *         - elements (Elements): Members of the classes, inherited ones included.
     */
    private RenameLocals(Trees trees, Elements elements) {
        this.trees = trees;
        this.elements = elements;
    }

    /**
     * Parse and check every source file, then rename the variables of each file in place.
     *
     * Parameters:
     *     Mandatory:
     *         - arguments (String[]): The source folder, then the classpath to compile it with.
     * Raises:
     *     IOException: A source file could not be read or written.
     */
    public static void main(String[] arguments) throws IOException {
        List<Path> sources = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(Path.of(arguments[0]))) {
            Iterator<Path> iterator = paths.iterator();
            while (iterator.hasNext()) {
                Path eachPath = iterator.next();
                if (eachPath.toString().endsWith(".java")) {
                    sources.add(eachPath);
                }
            }
        }

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        StandardJavaFileManager fileManager =
            compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8);
        List<String> options = List.of(
            "--release", "8", "-proc:none", "-nowarn", "-Xlint:-options",
            "-classpath", arguments[1]);
        JavacTask task = (JavacTask) compiler.getTask(
            null, fileManager, diagnostics, options, null,
            fileManager.getJavaFileObjectsFromPaths(sources));
        Iterable<? extends CompilationUnitTree> units = task.parse();
        task.analyze();
        exitOnErrors(diagnostics);

        RenameLocals renamer = new RenameLocals(Trees.instance(task), task.getElements());
        int changedFiles = 0;
        for (CompilationUnitTree eachUnit : units) {
            if (renamer.renameFile(eachUnit)) {
                changedFiles++;
            }
        }
        System.out.println("RenameLocals: " + sources.size() + " files, " + changedFiles
            + " changed, " + renamer.counts);
    }

    /**
     * Stop with the compiler's errors when the sources do not compile; renaming needs every
     * name resolved.
     *
     * Parameters:
     *     Mandatory:
     *         - diagnostics (DiagnosticCollector<JavaFileObject>): What javac reported.
     */
    private static void exitOnErrors(DiagnosticCollector<JavaFileObject> diagnostics) {
        int errors = 0;
        for (Diagnostic<? extends JavaFileObject> eachDiagnostic : diagnostics.getDiagnostics()) {
            if (eachDiagnostic.getKind() == Diagnostic.Kind.ERROR) {
                if (errors < MAX_ERRORS_SHOWN) {
                    System.err.println(eachDiagnostic);
                }
                errors++;
            }
        }
        if (errors > 0) {
            System.err.println("RenameLocals: " + errors + " compile errors; nothing renamed");
            System.exit(1);
        }
    }

    /**
     * Rename the variables of one file and write it back if anything changed.
     *
     * Parameters:
     *     Mandatory:
     *         - unit (CompilationUnitTree): The parsed and analysed file.
     * Returns:
     *     boolean: true when the file was written.
     * Raises:
     *     IOException: The file could not be read or written.
     */
    private boolean renameFile(CompilationUnitTree unit) throws IOException {
        String text = unit.getSourceFile().getCharContent(true).toString();
        NavigableMap<Integer, String[]> edits = new TreeMap<>();

        new TreePathScanner<Void, Void>() {
            @Override
            public Void visitMethod(MethodTree method, Void unused) {
                renameMember(unit, getCurrentPath(), text, edits);
                return null;
            }

            @Override
            public Void visitBlock(BlockTree block, Void unused) {
                renameMember(unit, getCurrentPath(), text, edits);
                return null;
            }

            @Override
            public Void visitVariable(VariableTree field, Void unused) {
                if (field.getInitializer() != null) {
                    renameMember(unit, getCurrentPath(), text, edits);
                }
                return null;
            }
        }.scan(unit, null);

        if (edits.isEmpty()) {
            return false;
        }
        StringBuilder renamed = new StringBuilder(text);
        for (Map.Entry<Integer, String[]> eachEdit : edits.descendingMap().entrySet()) {
            int start = eachEdit.getKey();
            renamed.replace(start, start + eachEdit.getValue()[0].length(), eachEdit.getValue()[1]);
        }
        Files.writeString(Path.of(unit.getSourceFile().toUri()), renamed, StandardCharsets.UTF_8);

        return true;
    }

    /**
     * Rename the variables of one class member: a method, an initializer block, or a field's
     * initializer. Everything nested in it (anonymous and local classes) counts as part of it,
     * so a new name is checked against every name that code can see.
     *
     * Parameters:
     *     Mandatory:
     *         - unit (CompilationUnitTree): The file.
     *         - memberPath (TreePath): The member.
     *         - text (String): The file's text, to check each edit against.
     *         - edits (NavigableMap<Integer, String[]>): Gets position -> {old name, new name}.
     */
    private void renameMember(
        CompilationUnitTree unit,
        TreePath memberPath,
        String text,
        NavigableMap<Integer, String[]> edits
    ) {
        Set<String> usedNames = new HashSet<>();
        Map<Element, Variable> variables = new LinkedHashMap<>();
        Map<Element, List<IdentifierTree>> references = new HashMap<>();
        Map<Element, String> usedAs = new HashMap<>();
        Set<VariableTree> loopCounters = new HashSet<>();

        new TreePathScanner<Void, Void>() {
            @Override
            public Void visitMethodInvocation(MethodInvocationTree call, Void unused) {
                noteArguments(getCurrentPath(), call.getArguments(), usedAs);
                return super.visitMethodInvocation(call, unused);
            }

            @Override
            public Void visitNewClass(NewClassTree creation, Void unused) {
                noteArguments(getCurrentPath(), creation.getArguments(), usedAs);
                return super.visitNewClass(creation, unused);
            }

            @Override
            public Void visitAssignment(AssignmentTree assignment, Void unused) {
                // this.motionX = d3: d3 is the motion on x.
                if (assignment.getVariable() instanceof MemberSelectTree target
                        && assignment.getExpression() instanceof IdentifierTree source) {
                    Element field = trees.getElement(new TreePath(getCurrentPath(), target));
                    Element local = trees.getElement(new TreePath(getCurrentPath(), source));
                    String fieldName = target.getIdentifier().toString();
                    boolean isLowerCase = !fieldName.equals(fieldName.toUpperCase());
                    if (field != null && field.getKind() == ElementKind.FIELD && local != null
                            && isLowerCase && !MEANINGLESS_NAME.matcher(fieldName).matches()) {
                        usedAs.putIfAbsent(local, fieldName);
                    }
                }
                return super.visitAssignment(assignment, unused);
            }

            @Override
            public Void visitVariable(VariableTree variable, Void unused) {
                usedNames.add(variable.getName().toString());
                Element element = trees.getElement(getCurrentPath());
                if (element != null && isCandidate(element)) {
                    String assignedName = null;
                    if (variable.getInitializer() != null) {
                        assignedName = nameFromValue(
                            new TreePath(getCurrentPath(), variable.getInitializer()),
                            element.asType());
                    }
                    variables.put(element, new Variable(variable, element, assignedName,
                                                        loopCounters.contains(variable)));
                }
                return super.visitVariable(variable, unused);
            }

            @Override
            public Void visitIdentifier(IdentifierTree identifier, Void unused) {
                usedNames.add(identifier.getName().toString());
                Element element = trees.getElement(getCurrentPath());
                if (element != null && LOCAL_KINDS.contains(element.getKind())) {
                    references.computeIfAbsent(element, key -> new ArrayList<>()).add(identifier);
                }
                return super.visitIdentifier(identifier, unused);
            }

            @Override
            public Void visitClass(ClassTree nested, Void unused) {
                // Inside a nested class its fields, inherited ones too, hide outer locals.
                Element type = trees.getElement(getCurrentPath());
                if (type != null) {
                    for (Element eachMember : elements.getAllMembers((TypeElement) type)) {
                        if (eachMember.getKind() == ElementKind.FIELD) {
                            usedNames.add(eachMember.getSimpleName().toString());
                        }
                    }
                }
                return super.visitClass(nested, unused);
            }

            @Override
            public Void visitForLoop(ForLoopTree loop, Void unused) {
                if (!loop.getUpdate().isEmpty()) {
                    for (StatementTree eachStatement : loop.getInitializer()) {
                        if (eachStatement instanceof VariableTree counter) {
                            loopCounters.add(counter);
                        }
                    }
                }
                return super.visitForLoop(loop, unused);
            }
        }.scan(memberPath, null);

        SourcePositions positions = trees.getSourcePositions();
        for (Variable eachVariable : variables.values()) {
            String oldName = eachVariable.tree().getName().toString();
            String newName = chooseName(eachVariable, usedAs.get(eachVariable.element()));
            if (newName == null || newName.equals(oldName)) {
                count("kept");
                continue;
            }
            String uniqueName = newName;
            int suffix = 2;
            while (usedNames.contains(uniqueName)) {
                uniqueName = newName + suffix;
                suffix++;
            }
            usedNames.add(uniqueName);

            addEdit(edits, text, ((JCTree) eachVariable.tree()).pos, oldName, uniqueName);
            for (IdentifierTree eachReference : references.getOrDefault(eachVariable.element(), List.of())) {
                int start = (int) positions.getStartPosition(unit, eachReference);
                addEdit(edits, text, start, oldName, uniqueName);
            }
        }
    }

    /**
     * Whether a variable has a name Vineflower or MCInjector made up rather than a real one.
     *
     * Parameters:
     *     Mandatory:
     *         - element (Element): A variable javac resolved.
     * Returns:
     *     boolean: true for i, d0, flag, itemstack, aint, p_1234_1_, lvt_5_1_; false for
     *     fields and for parameters the mappings name.
     */
    private static boolean isCandidate(Element element) {
        if (!LOCAL_KINDS.contains(element.getKind())) {
            return false;
        }
        String name = element.getSimpleName().toString();
        if (SRG_NAME.matcher(name).matches()) {
            return true;
        }
        if (element.getKind() == ElementKind.PARAMETER) {
            return false;
        }
        if (TYPE_ONLY_NAME.matcher(name).matches()) {
            return true;
        }
        String typeName = jadName(element.asType());

        return typeName != null && TRAILING_DIGITS.matcher(name).replaceFirst("").equals(typeName);
    }

    /**
     * Remember, for each argument that is a plain variable, the name of the parameter it is
     * passed to: setPosition(d0, d1, d2) says d0, d1 and d2 are x, y and z. Only the first
     * use of a variable counts.
     *
     * Parameters:
     *     Mandatory:
     *         - callPath (TreePath): A method call or constructor call.
     *         - arguments (List<? extends ExpressionTree>): Its arguments.
     *         - usedAs (Map<Element, String>): Gets variable -> parameter name.
     */
    private void noteArguments(
        TreePath callPath,
        List<? extends ExpressionTree> arguments,
        Map<Element, String> usedAs
    ) {
        if (!(trees.getElement(callPath) instanceof ExecutableElement callee)) {
            return;
        }
        String owner = callee.getEnclosingElement().toString();
        if (owner.equals(MATH_HELPER) || owner.startsWith("java.")) {
            return;
        }

        List<? extends VariableElement> parameters = callee.getParameters();
        for (int index = 0; index < arguments.size() && !parameters.isEmpty(); index++) {
            if (!(arguments.get(index) instanceof IdentifierTree argument)) {
                continue;
            }
            Element variable = trees.getElement(new TreePath(callPath, argument));
            // A varargs call passes its extra arguments to the last parameter.
            int parameterIndex = Math.min(index, parameters.size() - 1);
            String name = parameters.get(parameterIndex).getSimpleName().toString();
            if (variable != null && !MEANINGLESS_NAME.matcher(name).matches()) {
                usedAs.putIfAbsent(variable, name);
            }
        }
    }

    /**
     * The name a variable gets. A parameter: from its type, or for a primitive from what it
     * is passed to. A local: as a loop counter, from the value it starts with, for a primitive
     * or String from what it is passed to, or from its type, in that order.
     *
     * Parameters:
     *     Mandatory:
     *         - variable (Variable): A candidate.
     *         - usedAs (String): The parameter or field it is first passed to, or null.
     * Returns:
     *     String: The name before it is made unique, or null to keep the current one.
     */
    private String chooseName(
        Variable variable,
        String usedAs
    ) {
        TypeMirror type = variable.element().asType();
        String fromType = usable(typeName(type));
        String fromUse = null;
        // An object's type says more than a parameter name like entityIn or worldIn.
        if (type.getKind().isPrimitive() || type.toString().equals("java.lang.String")) {
            fromUse = usable(usedAs);
        }

        if (variable.element().getKind() == ElementKind.PARAMETER) {
            if (fromUse != null) {
                return counted(fromUse, "parameter");
            }
            return counted(fromType, "parameter");
        }
        boolean isWholeNumber = type.getKind() == TypeKind.INT || type.getKind() == TypeKind.LONG;
        if (variable.isLoopCounter() && isWholeNumber) {
            return counted("index", "loop counter");
        }
        String fromValue = usable(variable.assignedName());
        if (fromValue != null) {
            return counted(fromValue, "from its value");
        }
        if (fromUse != null) {
            return counted(fromUse, "from its use");
        }
        // List list, Object object: the type's name already is the name.
        String oldBase = TRAILING_DIGITS.matcher(variable.tree().getName().toString())
            .replaceFirst("");
        if (fromType == null || fromType.equals(oldBase)) {
            return null;
        }

        return counted(fromType, "from its type");
    }

    /**
     * A name, unless it is missing or a Java keyword (getClass() would give "class").
     *
     * Parameters:
     *     Mandatory:
     *         - name (String): A proposed name, or null.
     * Returns:
     *     String: The name, or null.
     */
    private static String usable(String name) {
        if (name == null || JAVA_KEYWORDS.contains(name)) {
            return null;
        }

        return name;
    }

    /**
     * Count a chosen name under its reason for the summary.
     *
     * Parameters:
     *     Mandatory:
     *         - name (String): The chosen name, or null when there is none.
     *         - reason (String): Where it came from, e.g. "from its value".
     * Returns:
     *     String: name, unchanged.
     */
    private String counted(String name, String reason) {
        if (name != null) {
            count(reason);
        }

        return name;
    }

    /**
     * A name from the value a variable starts with: a getter's name without "get", a
     * predicate's name, size(), or the field read.
     *
     * Parameters:
     *     Mandatory:
     *         - valuePath (TreePath): The initializer.
     *         - type (TypeMirror): The variable's type.
     * Returns:
     *     String: e.g. "currentItem" for inventory.getCurrentItem(), or null.
     */
    private String nameFromValue(TreePath valuePath, TypeMirror type) {
        Tree value = valuePath.getLeaf();
        while (value instanceof ParenthesizedTree || value instanceof TypeCastTree) {
            if (value instanceof ParenthesizedTree parenthesized) {
                value = parenthesized.getExpression();
            } else {
                // A cast to an object type says more than the value: (EntityPlayer)entityIn.
                if (!type.getKind().isPrimitive()) {
                    return null;
                }
                value = ((TypeCastTree) value).getExpression();
            }
            valuePath = new TreePath(valuePath, value);
        }

        if (value instanceof MethodInvocationTree call) {
            String method = memberName(call.getMethodSelect());
            Matcher getter = GETTER.matcher(method);
            if (getter.matches()) {
                String gotten = getter.group(1);
                Matcher shortened = BEFORE_PREPOSITION.matcher(gotten);
                if (shortened.matches()) {
                    gotten = shortened.group(1);
                }
                return lowerCamel(gotten);
            }
            if (type.getKind() == TypeKind.BOOLEAN && PREDICATE.matcher(method).matches()) {
                return method;
            }
            if (method.equals("size")) {
                return method;
            }
            return null;
        }
        // Only x.field: a bare field name is used in the method already, so it would clash.
        if (value instanceof MemberSelectTree member) {
            Element element = trees.getElement(valuePath);
            String field = member.getIdentifier().toString();
            boolean isField = element != null && element.getKind() == ElementKind.FIELD;
            boolean isArrayLength = element == null && field.equals("length");
            // Fields like stone or posX; not constants like UP or MAX_VALUE.
            boolean isLowerCase = !field.equals(field.toUpperCase());
            if ((isField || isArrayLength) && isLowerCase) {
                return field;
            }
        }

        return null;
    }

    /**
     * The last name of a method select or field access: getItem for this.inventory.getItem.
     *
     * Parameters:
     *     Mandatory:
     *         - select (ExpressionTree): A MemberSelectTree or IdentifierTree.
     * Returns:
     *     String: The name, or "" for anything else.
     */
    private static String memberName(ExpressionTree select) {
        if (select instanceof MemberSelectTree member) {
            return member.getIdentifier().toString();
        }
        if (select instanceof IdentifierTree identifier) {
            return identifier.getName().toString();
        }

        return "";
    }

    /**
     * The name a type gives a variable: IBlockState -> blockState, EnumFacing -> facing,
     * ItemStack[] -> itemStacks, int[] -> ints.
     *
     * Parameters:
     *     Mandatory:
     *         - type (TypeMirror): The variable's type.
     * Returns:
     *     String: The name, or null for primitives and type variables.
     */
    private static String typeName(TypeMirror type) {
        if (type instanceof ArrayType array) {
            TypeMirror component = array.getComponentType();
            if (component.getKind().isPrimitive()) {
                return plural(component.toString());
            }
            String componentName = typeName(component);
            if (componentName == null) {
                return null;
            }
            if (component instanceof ArrayType) {
                return componentName + "Array";
            }
            return plural(componentName);
        }
        if (!(type instanceof DeclaredType declared)) {
            return null;
        }

        String simpleName = declared.asElement().getSimpleName().toString();
        Matcher interfacePrefix = INTERFACE_PREFIX.matcher(simpleName);
        if (interfacePrefix.matches()) {
            simpleName = interfacePrefix.group(1);
        }
        Matcher enumPrefix = ENUM_PREFIX.matcher(simpleName);
        if (enumPrefix.matches()) {
            simpleName = enumPrefix.group(1);
        }

        return lowerCamel(simpleName);
    }

    /**
     * The name Vineflower's JAD-style naming derives from a type, before its number.
     *
     * Parameters:
     *     Mandatory:
     *         - type (TypeMirror): A variable's type.
     * Returns:
     *     String: e.g. "itemstack" for ItemStack, "aint" for int[]; null otherwise.
     */
    private static String jadName(TypeMirror type) {
        if (type instanceof ArrayType array) {
            String componentName = jadName(array.getComponentType());
            if (componentName == null) {
                return null;
            }
            return "a" + componentName;
        }
        if (type.getKind().isPrimitive()) {
            return type.toString();
        }
        if (type instanceof DeclaredType declared) {
            return declared.asElement().getSimpleName().toString().toLowerCase();
        }

        return null;
    }

    /**
     * Lower-case the leading capitals of a type or getter name, keeping acronyms whole.
     *
     * Parameters:
     *     Mandatory:
     *         - name (String): e.g. "NBTTagCompound", "BlockPos", "X".
     * Returns:
     *     String: e.g. "nbtTagCompound", "blockPos", "x".
     */
    private static String lowerCamel(String name) {
        Matcher capitals = LEADING_CAPITALS.matcher(name);
        if (!capitals.find()) {
            return name;
        }

        return capitals.group().toLowerCase() + name.substring(capitals.end());
    }

    /**
     * The English plural of a name, for arrays.
     *
     * Parameters:
     *     Mandatory:
     *         - name (String): e.g. "itemStack", "entry", "box".
     * Returns:
     *     String: e.g. "itemStacks", "entries", "boxes".
     */
    private static String plural(String name) {
        if (name.endsWith("s") || name.endsWith("x") || name.endsWith("ch")
                || name.endsWith("sh")) {
            return name + "es";
        }
        if (name.endsWith("y") && name.length() > 1
                && "aeiou".indexOf(name.charAt(name.length() - 2)) < 0) {
            return name.substring(0, name.length() - 1) + "ies";
        }

        return name + "s";
    }

    /**
     * Record one replacement after checking the old name really is at that position.
     *
     * Parameters:
     *     Mandatory:
     *         - edits (NavigableMap<Integer, String[]>): The file's edits.
     *         - text (String): The file's text.
     *         - start (int): Where the old name starts.
     *         - oldName (String): The name there now.
     *         - newName (String): Its replacement.
     * Raises:
     *     IllegalStateException: The text at start is not oldName.
     */
    private static void addEdit(
        NavigableMap<Integer, String[]> edits,
        String text,
        int start,
        String oldName,
        String newName
    ) {
        if (!text.startsWith(oldName, start)) {
            throw new IllegalStateException("expected " + oldName + " at " + start);
        }
        edits.put(start, new String[] {oldName, newName});
    }

    /**
     * Count one renamed or kept variable for the summary.
     *
     * Parameters:
     *     Mandatory:
     *         - reason (String): Why, e.g. "from its value".
     */
    private void count(String reason) {
        counts.merge(reason, 1, Integer::sum);
    }
}
