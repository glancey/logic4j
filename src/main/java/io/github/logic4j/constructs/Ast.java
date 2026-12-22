package io.github.logic4j.constructs;

import java.util.List;

/**
 * Renders a {@link Term} or {@link Formula} as an indented abstract-syntax tree,
 * e.g.
 *
 * <pre>
 * Logical_Formula ∧
 * ├─ Relation p
 * │  └─ Constant C
 * └─ Relation q
 *    └─ Constant D
 * </pre>
 */
public final class Ast {

    private Ast() {
    }

    /**
     * Renders {@code node} as a multi-line indented tree.
     *
     * @param node a {@link Term} or {@link Formula}
     * @return the tree, without a trailing newline
     */
    public static String render(Object node) {
        StringBuilder out = new StringBuilder(label(node));
        renderChildren(out, children(node), "");
        return out.toString();
    }

    private static void renderChildren(StringBuilder out, List<Object> children, String prefix) {
        for (int i = 0; i < children.size(); i++) {
            boolean last = i == children.size() - 1;
            Object child = children.get(i);
            out.append('\n').append(prefix).append(last ? "└─ " : "├─ ").append(label(child));
            renderChildren(out, children(child), prefix + (last ? "   " : "│  "));
        }
    }

    private static String label(Object node) {
        return switch (node) {
            case Variable v -> "Variable " + v.symbol();
            case Constant c -> "Constant " + c.symbol();
            case Operation o -> "Operation " + o.operator().symbol();
            case Relation r -> "Relation " + r.relation().symbol();
            case Comparative_Formula ignored -> "Comparative_Formula =";
            case Logical_Formula l -> "Logical_Formula " + l.connective().symbol();
            case Existential_Formula e ->
                    "Existential_Formula " + e.quantifier().symbol() + e.variable().symbol();
            case Term_List ignored -> "Term_List";
            case Formula_List ignored -> "Formula_List";
            case null -> "null";
            default -> node.getClass().getSimpleName();
        };
    }

    private static List<Object> children(Object node) {
        return switch (node) {
            case Operation o -> List.copyOf(o.arguments().terms());
            case Relation r -> List.copyOf(r.arguments().terms());
            case Comparative_Formula c -> List.of(c.left(), c.right());
            case Logical_Formula l -> l.right() == null
                    ? List.of(l.left())
                    : List.of(l.left(), l.right());
            case Existential_Formula e -> List.of(e.formula());
            case Term_List t -> List.copyOf(t.terms());
            case Formula_List f -> List.copyOf(f.formulas());
            default -> List.of();
        };
    }
}
