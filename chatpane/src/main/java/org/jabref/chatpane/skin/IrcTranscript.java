package org.jabref.chatpane.skin;

import java.util.ArrayList;
import java.util.List;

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
        RichParagraph.Builder first = paragraphFor(lines.getFirst(), !continued, context)
                .addWithStyleNames(time, names("message-time", message, continued))
                .addSegment(" ")
                .addWithStyleNames(sender, names("message-sender", message, continued))
                .addSegment(" ");
        List<TranscriptLine> paragraphs = new ArrayList<>();
        List<TranscriptLine.Link> links = List.of();
        if (lines.getFirst().kind() == TextLine.Kind.TABLE) {
            // A paragraph is text or a table: behind the prefix the table goes into the text, as
            // wide as it likes.
            List<String> text = TranscriptSegments.styleNames("message-text", message, continued);
            first.addInlineNode(() -> new TableGrid(lines.getFirst(), text, context));
        } else {
            links = addLine(first, prefixLength(message), lines.getFirst(), message, continued, context.found(message, 0));
        }
        paragraphs.add(new TranscriptLine(first.build(), links));
        for (int i = 1; i < lines.size(); i++) {
            paragraphs.add(TranscriptSegments.built(lines.get(i), i, message, continued, context));
        }
        return paragraphs;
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
