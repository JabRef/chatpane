package org.jabref.chatpane.skin;

import java.util.function.Supplier;
import java.util.stream.Collectors;

import javafx.scene.layout.Region;

import jfx.incubator.scene.control.richtext.model.RichParagraph;
import jfx.incubator.scene.control.richtext.model.StyledSegment;

import org.jabref.chatpane.TextLine;

/// The paragraph of a table: shown as its [TableGrid], and — unlike `RichParagraph.of(region)`,
/// which has no text — copied as text, a row per line with tabs between the cells, when a
/// selection spans it. Inside the table nothing can be selected: the area draws a region
/// paragraph as the region alone.
// [impl->dsn~tables~1]
final class TableParagraph extends RichParagraph {

    private final Supplier<Region> grid;
    private final String text;

    TableParagraph(TextLine table, Supplier<Region> grid) {
        this.grid = grid;
        this.text = table.rows().stream()
                .map(row -> row.stream().map(TextLine::plainText).collect(Collectors.joining("\t")))
                .collect(Collectors.joining("\n"));
    }

    @Override
    public Supplier<Region> getParagraphRegion() {
        return grid;
    }

    @Override
    public String getPlainText() {
        return text;
    }

    @Override
    public int getSegmentCount() {
        return 1;
    }

    @Override
    public StyledSegment getSegment(int index) {
        return StyledSegment.of(text);
    }
}
