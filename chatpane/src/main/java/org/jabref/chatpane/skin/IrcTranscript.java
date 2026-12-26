package org.jabref.chatpane.skin;

import java.util.ArrayList;
import java.util.List;

import javafx.geometry.Insets;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import jfx.incubator.scene.control.richtext.TextPos;
import jfx.incubator.scene.control.richtext.model.RichParagraph;

import org.jabref.chatpane.ChatMessage;
import org.jabref.chatpane.TextLine;

import static org.jabref.chatpane.skin.TranscriptSegments.addLine;
import static org.jabref.chatpane.skin.TranscriptSegments.names;
import static org.jabref.chatpane.skin.TranscriptSegments.paragraphFor;

/// [org.jabref.chatpane.MessageLayout#IRC]: the first line of a message as
/// `time <sender> text`, every further rendered line a paragraph of its own.
// [impl->dsn~transcript-paragraphs~6]
final class IrcTranscript implements TranscriptFormat {

    private final RenderContext context;

    IrcTranscript(RenderContext context) {
        this.context = context;
    }

    @Override
    public List<TranscriptLine> paragraphs(ChatMessage message, boolean continued) {
        List<TextLine> lines = context.lines(message);
        String time = context.time(message.sentAt());
        String sender = "<" + message.sender() + ">";
        List<TranscriptLine> paragraphs = new ArrayList<>();
        if (lines.getFirst().kind() == TextLine.Kind.TABLE) {
            paragraphs.add(prefixedTable(time, sender, lines.getFirst(), message, continued));
        } else {
            RichParagraph.Builder first = paragraphFor(lines.getFirst(), !continued, context)
                    .addWithStyleNames(time, names("message-time", message, continued))
                    .addSegment(" ")
                    .addWithStyleNames(sender, names("message-sender", message, continued))
                    .addSegment(" ");
            List<TranscriptLine.Link> links = addLine(first, prefixLength(message), lines.getFirst(), message, continued,
                    context.found(message, 0));
            paragraphs.add(new TranscriptLine(first.build(), links));
        }
        for (int i = 1; i < lines.size(); i++) {
            paragraphs.add(TranscriptSegments.built(lines.get(i), i, message, continued, context));
        }
        return paragraphs;
    }

    /// A message that starts with a table: a paragraph is text or a region, so the prefix goes into
    /// the region, beside the table, which gets the rest of the width.
    // [impl->dsn~tables~2]
    private TranscriptLine prefixedTable(String time, String sender, TextLine table, ChatMessage message, boolean continued) {
        return new TranscriptLine(new TableParagraph(time + " " + sender + " ", table, () -> {
            TextFlow prefix = new TextFlow(text(time, names("message-time", message, continued)), new Text(" "),
                    text(sender, names("message-sender", message, continued)), new Text(" "));
            prefix.setMinWidth(Region.USE_PREF_SIZE);
            TableGrid grid = new TableGrid(table, TranscriptSegments.styleNames("message-text", message, continued), context);
            HBox.setHgrow(grid, Priority.ALWAYS);
            HBox line = new HBox(prefix, grid);
            line.setPadding(new Insets(continued ? 0 : TranscriptSegments.GROUP_GAP, 0, 0, 0));
            return line;
        }), List.of());
    }

    private static Text text(String content, String[] styleNames) {
        Text text = new Text(content);
        text.getStyleClass().addAll(styleNames);
        return text;
    }

    /// The first line follows the prefix `time <sender> `.
    @Override
    public TextPos locate(ChatMessage message, boolean continued, int line, int offset) {
        return TextPos.ofLeading(line, line == 0 ? prefixLength(message) + offset : offset);
    }

    /// The length of `time <sender> `.
    private int prefixLength(ChatMessage message) {
        return context.time(message.sentAt()).length() + 1 + message.sender().length() + 2 + 1;
    }

    @Override
    public int paragraphCount(ChatMessage message, boolean continued) {
        return context.lineCount(message);
    }
}
