package org.jabref.chatpane.skin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javafx.geometry.HPos;
import javafx.geometry.Orientation;
import javafx.geometry.VPos;
import javafx.scene.Cursor;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import org.jspecify.annotations.Nullable;

import org.jabref.chatpane.TextLine;
import org.jabref.chatpane.TextSpan;

/// A table line ([TextLine.Kind#TABLE]) as nodes: one `TextFlow` per cell (style class
/// `message-table-cell`), the runs in it `Text`s with the style names message text has everywhere (plus
/// `line-table-header` in the first row), and a thin `message-table-rule` between rows.
///
/// A column is as wide as its widest cell. Where the table gets less than that, the widest
/// columns give way first ([#fit]) and their cells wrap, so the table never is wider than its
/// place — a bubble, the transcript.
///
/// The text area takes it as a paragraph of its own ([TableParagraph]) and draws nothing but this
/// node for it: no selection inside the table, no find highlight.
// [impl->dsn~tables~2]
final class TableGrid extends Region {

    private static final double RULE = 1;

    private final List<List<TextFlow>> rows = new ArrayList<>();
    private final List<Region> rules = new ArrayList<>();
    private final double gapAbove;
    private final double indent;
    private final int columns;

    /// `names` are the style names of the message's text (`message-text`, its direction, …).
    TableGrid(TextLine table, List<String> names, RenderContext context) {
        this.gapAbove = table.startsBlock() ? context.gapAbove(table) : 0;
        this.indent = TranscriptSegments.INDENT * table.level();
        getStyleClass().add("message-table");
        for (List<TextLine> row : table.rows()) {
            List<TextFlow> cells = new ArrayList<>();
            for (TextLine cell : row) {
                TextFlow flow = new TextFlow();
                flow.getStyleClass().add("message-table-cell");
                for (TextSpan span : cell.spans()) {
                    flow.getChildren().add(text(span, names, rows.isEmpty(), context));
                }
                cells.add(flow);
                getChildren().add(flow);
            }
            if (!rows.isEmpty()) {
                Region rule = new Region();
                rule.getStyleClass().add("message-table-rule");
                rules.add(rule);
                getChildren().add(rule);
            }
            rows.add(cells);
        }
        columns = rows.stream().mapToInt(List::size).max().orElse(0);
    }

    private static Text text(TextSpan span, List<String> names, boolean header, RenderContext context) {
        Text text = new Text(span.text());
        text.getStyleClass().addAll(names);
        text.getStyleClass().add("line-table");
        if (header) {
            text.getStyleClass().add("line-table-header");
        }
        span.styles().stream().sorted().forEach(style -> text.getStyleClass().add("span-" + style.cssName()));
        @Nullable String target = span.link();
        if (target != null) {
            text.getStyleClass().add("span-link");
            // For the context menu (MessageMenu): the area finds no text position inside a table.
            text.setUserData(target);
            if (context.linksActive()) {
                text.setCursor(Cursor.HAND);
            }
            text.setOnMouseClicked(event -> {
                if (context.linksActive() && event.getButton() == MouseButton.PRIMARY && event.isStillSincePress()
                        && event.getClickCount() == 1) {
                    context.openLink(target);
                    event.consume();
                }
            });
        }
        return text;
    }

    /// The widths of columns that would like to be `natural` wide in `available`: as they like if
    /// that fits; else the narrow ones as they like and the wide ones the same share of the rest.
    static double[] fit(double[] natural, double available) {
        double[] sorted = natural.clone();
        Arrays.sort(sorted);
        double rest = available;
        double cap = Double.MAX_VALUE;
        for (int i = 0; i < sorted.length; i++) {
            double share = Math.max(0, rest / (sorted.length - i));
            if (sorted[i] > share) {
                cap = share;
                break;
            }
            rest -= sorted[i];
        }
        double[] widths = new double[natural.length];
        for (int i = 0; i < natural.length; i++) {
            widths[i] = Math.min(natural[i], cap);
        }
        return widths;
    }

    private double[] natural() {
        double[] widths = new double[columns];
        for (List<TextFlow> row : rows) {
            for (int i = 0; i < row.size(); i++) {
                widths[i] = Math.max(widths[i], Math.ceil(row.get(i).prefWidth(-1)));
            }
        }
        return widths;
    }

    private double rowHeight(List<TextFlow> row, double[] widths) {
        double height = 0;
        for (int i = 0; i < row.size(); i++) {
            height = Math.max(height, row.get(i).prefHeight(widths[i]));
        }
        return Math.ceil(height);
    }

    /// Left of the columns: the inset and the indentation of the list item or quote around the table.
    private double left() {
        return snappedLeftInset() + indent;
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    @Override
    protected double computeMinWidth(double height) {
        return left() + snappedRightInset();
    }

    @Override
    protected double computePrefWidth(double height) {
        return Arrays.stream(natural()).sum() + left() + snappedRightInset();
    }

    @Override
    protected double computeMinHeight(double width) {
        return computePrefHeight(width);
    }

    @Override
    protected double computePrefHeight(double width) {
        double[] widths = fit(natural(), (width < 0 ? prefWidth(-1) : width) - left() - snappedRightInset());
        double height = gapAbove + snappedTopInset() + snappedBottomInset() + rules.size() * RULE;
        for (List<TextFlow> row : rows) {
            height += rowHeight(row, widths);
        }
        return height;
    }

    @Override
    protected void layoutChildren() {
        double[] widths = fit(natural(), getWidth() - left() - snappedRightInset());
        double tableWidth = Arrays.stream(widths).sum();
        double y = gapAbove + snappedTopInset();
        for (int r = 0; r < rows.size(); r++) {
            if (r > 0) {
                rules.get(r - 1).resizeRelocate(left(), y, tableWidth, RULE);
                y += RULE;
            }
            List<TextFlow> row = rows.get(r);
            double height = rowHeight(row, widths);
            double x = left();
            for (int i = 0; i < row.size(); i++) {
                layoutInArea(row.get(i), x, y, widths[i], height, 0, HPos.LEFT, VPos.TOP);
                x += widths[i];
            }
            y += height;
        }
    }
}
