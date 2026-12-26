package org.jabref.chatpane;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/// One line of a rendered message body — a paragraph of the IRC or modern transcript, a line in
/// a bubble. What a [MessageRenderer] turns a message text into.
///
/// @param kind        what the line is; the rendered text carries it as a CSS style name `line-<name>`
/// @param level       heading level (1–6) for [Kind#HEADING], nesting depth (1 = outermost) for
///                    [Kind#LIST_ITEM], [Kind#QUOTE] and a [Kind#TABLE] in one, 0 otherwise;
///                    nesting indents the line
/// @param startsBlock whether the line starts a new block after an earlier one (a paragraph after a
///                    list, …); such a line gets a little space above it
/// @param spans       the text, run by run; empty for an empty line and for a [Kind#TABLE]
/// @param rows        the rows of a [Kind#TABLE], the header row first; each row its cells, each cell
///                    a line of which only the spans count. Empty for every other kind.
public record TextLine(Kind kind, int level, boolean startsBlock, List<TextSpan> spans, List<List<TextLine>> rows) {

    /// What a line is.
    public enum Kind {
        PARAGRAPH, HEADING, QUOTE, LIST_ITEM, CODE_BLOCK,

        /// A whole table in one line ([TextLine#rows()]): laid out in columns as wide as their
        /// cells need, cells wrapping where the table is wider than its place. A selection that
        /// spans the table copies it, a row per line with tabs between the cells; inside the
        /// table nothing can be selected, and find does not look into it.
        TABLE;

        /// The CSS name, e.g. `list-item`; the rendered text carries it as `line-list-item`.
        public String cssName() {
            return name().toLowerCase(Locale.ROOT).replace('_', '-');
        }
    }

    public TextLine {
        Objects.requireNonNull(kind, "kind");
        if (level < 0) {
            throw new IllegalArgumentException("level must not be negative: " + level);
        }
        spans = List.copyOf(spans);
        rows = rows.stream().map(List::copyOf).toList();
    }

    /// A line that is not a table.
    public TextLine(Kind kind, int level, boolean startsBlock, List<TextSpan> spans) {
        this(kind, level, startsBlock, spans, List.of());
    }

    /// A table of `rows`, the header row first; each row its cells (see [#plain(String)] for a
    /// cell of unstyled text).
    public static TextLine table(boolean startsBlock, List<List<TextLine>> rows) {
        return table(0, startsBlock, rows);
    }

    /// A table inside a list item or a quote, indented by the nesting depth `level` like the lines
    /// around it.
    public static TextLine table(int level, boolean startsBlock, List<List<TextLine>> rows) {
        return new TextLine(Kind.TABLE, level, startsBlock, List.of(), rows);
    }

    /// A plain paragraph line of one unstyled span (none if `text` is empty).
    public static TextLine plain(String text) {
        return new TextLine(Kind.PARAGRAPH, 0, false, text.isEmpty() ? List.of() : List.of(TextSpan.plain(text)));
    }

    /// The text of all spans, as it reads (and copies).
    public String plainText() {
        return spans.stream().map(TextSpan::text).collect(Collectors.joining());
    }
}
