package org.jabref.chatpane.skin;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import javafx.application.Application;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.stage.Window;

import jfx.incubator.scene.control.richtext.RichTextArea;

import org.junit.jupiter.api.Test;

import org.jabref.chatpane.ChatMessage;
import org.jabref.chatpane.ChatPane;
import org.jabref.chatpane.FxTestApplication;
import org.jabref.chatpane.MessageLayout;
import org.jabref.chatpane.MessageRenderer;

import static org.jabref.chatpane.ChatMessage.Direction.INCOMING;
import static org.jabref.chatpane.ChatMessage.Direction.OUTGOING;
import static org.jabref.chatpane.FxThread.onFx;
import static org.jabref.chatpane.FxThread.settle;
import static org.assertj.core.api.Assertions.assertThat;

/// A Markdown table in a message: a grid in every layout, no wider than its place — the long
/// cell wraps in a bubble — and a small table makes a small bubble; copied as rows of cells. Messages: a wide table
/// between two paragraphs (incoming), a tiny one (outgoing).
// [utest->dsn~tables~2]
@FxTestApplication(TablesUiTest.TestApp.class)
class TablesUiTest {

    private static final Instant T0 = Instant.parse("2026-09-22T10:00:00Z");
    private static final String WIDE = "Here is the comparison:\n\n| Option | What it does | Cost |\n|---|---|---|\n"
            + "| **Grid** | Real columns, cells wrap when the table is wider than its place, styles stay | high |\n"
            + "| Tabs | `code` and a [link](https://example.org) | low |\n\nThat is all.";

    private static ChatPane pane;
    private static final List<String> OPENED = new ArrayList<>();

    public static class TestApp extends Application {

        @Override
        public void start(Stage stage) {
            pane = new ChatPane();
            pane.setMessageRenderer(MessageRenderer.markdown());
            pane.setLinkHandler(OPENED::add);
            pane.getMessages().addAll(List.of(
                    new ChatMessage("alice", WIDE, T0, INCOMING),
                    new ChatMessage("me", "| a | b |\n|---|---|\n| 1 | 2 |", T0.plusSeconds(600), OUTGOING)));
            stage.setScene(new Scene(pane, 560, 420));
            stage.show();
        }
    }

    /// The shown tables, top to bottom — not the ones a bubble measures its width with, whose
    /// parent is hidden. Call on the FX thread.
    private static List<Region> tables() {
        return pane.lookupAll(".message-table").stream()
                .map(Region.class::cast)
                .filter(table -> table.getParent().isVisible() && table.getWidth() > 0)
                .sorted(java.util.Comparator.comparingDouble(table -> table.localToScene(0, 0).getY()))
                .toList();
    }

    private static Text text(Node table, String content) {
        return (Text) table.lookupAll(".line-table").stream()
                .filter(node -> node instanceof Text text && text.getText().equals(content))
                .findFirst().orElseThrow();
    }

    private static void show(MessageLayout layout) throws Exception {
        onFx(() -> {
            pane.setMessageLayout(layout);
            return null;
        });
        settle(pane);
    }

    @Test
    void aTableIsAGridInEveryLayout() throws Exception {
        for (MessageLayout layout : MessageLayout.values()) {
            show(layout);
            List<List<String>> classes = onFx(() -> tables().stream()
                    .map(table -> List.copyOf(text(table, table == tables().getFirst() ? "Option" : "a").getStyleClass()))
                    .toList());
            assertThat(classes).as("%s", layout).hasSize(2);
            assertThat(classes.getFirst()).as("%s", layout).contains("message-text", "incoming", "line-table", "line-table-header");
        }
    }

    @Test
    void aWideTableWrapsItsCellsInsideTheBubbleAndASmallOneMakesASmallBubble() throws Exception {
        show(MessageLayout.BUBBLES);
        double[] measures = onFx(() -> {
            Region wide = tables().get(0);
            Region small = tables().get(1);
            Region body = (Region) pane.lookupAll(".message-body").stream()
                    .filter(node -> wide.localToScene(0, 0).getY() >= node.localToScene(0, 0).getY()
                            && ((Region) node).getWidth() > 0 && node.isVisible())
                    .max(java.util.Comparator.comparingDouble(node -> node.localToScene(0, 0).getY())).orElseThrow();
            double rowOfOneLine = text(wide, "Tabs").getParent().getLayoutBounds().getHeight();
            double wrappedRow = text(wide, "Grid").getParent().getLayoutBounds().getHeight();
            double below = body.localToScene(0, body.getHeight()).getY() - wide.localToScene(0, wide.getHeight()).getY();
            return new double[] {wide.getWidth(), body.getWidth(), wrappedRow / rowOfOneLine, below, small.getWidth()};
        });
        assertThat(measures[0]).as("table within the body").isLessThanOrEqualTo(measures[1] + 0.5);
        assertThat(measures[1]).as("body within the bubble's share").isLessThanOrEqualTo(560 * 0.7);
        assertThat(measures[2]).as("the long cell's row is taller").isGreaterThan(1.5);
        assertThat(measures[3]).as("the body holds the table and the line below it").isGreaterThan(10);
        assertThat(measures[4]).as("a small table stays small").isLessThan(100);
    }

    @Test
    void aLinkInACellOpens() throws Exception {
        show(MessageLayout.MODERN);
        onFx(() -> {
            OPENED.clear();
            Text link = text(tables().getFirst(), "link");
            link.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 1, 1, 1, 1, MouseButton.PRIMARY, 1,
                    false, false, false, false, false, false, false, true, false, true, null));
            return null;
        });
        assertThat(OPENED).containsExactly("https://example.org");
    }

    // [utest->dsn~link-menu~1]
    @Test
    void aLinkInACellHasTheApplicationsMenuEntries() throws Exception {
        show(MessageLayout.MODERN);
        List<String> texts = onFx(() -> {
            pane.setLinkMenuItems(target -> List.of(new MenuItem("Copy " + target)));
            Text link = text(tables().getFirst(), "link");
            Point2D screen = link.localToScreen(1, 1);
            link.fireEvent(new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, 1, 1,
                    screen.getX(), screen.getY(), false, null));
            pane.setLinkMenuItems(null);
            ContextMenu menu = Window.getWindows().stream().filter(ContextMenu.class::isInstance)
                    .map(ContextMenu.class::cast).findFirst().orElseThrow();
            List<String> shown = menu.getItems().stream().map(item -> String.valueOf(item.getText())).toList();
            menu.hide();
            return shown;
        });
        assertThat(texts).startsWith("Copy https://example.org", "null", "Copy", "Select All");
    }

    @Test
    void aDoubleClickOnALinkInACellOpensItOnce() throws Exception {
        show(MessageLayout.MODERN);
        List<String> opened = onFx(() -> {
            OPENED.clear();
            Text link = text(tables().getFirst(), "link");
            for (int clicks = 1; clicks <= 2; clicks++) {
                link.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 1, 1, 1, 1, MouseButton.PRIMARY, clicks,
                        false, false, false, false, false, false, false, true, false, true, null));
            }
            List<String> all = List.copyOf(OPENED);
            OPENED.clear();
            return all;
        });
        assertThat(opened).containsExactly("https://example.org");
    }

    @Test
    void anIrcMessageStartingWithATableWrapsAndCopies() throws Exception {
        List<ChatMessage> before = onFx(() -> List.copyOf(pane.getMessages()));
        try {
            onFx(() -> {
                pane.getMessages().setAll(new ChatMessage("bob", "| a | b |\n|---|---|\n| short | "
                        + "many words ".repeat(30) + "|", T0, INCOMING));
                return null;
            });
            show(MessageLayout.IRC);
            double[] right = onFx(() -> {
                Region table = tables().getFirst();
                return new double[] {table.localToScene(table.getLayoutBounds()).getMaxX(), pane.getWidth(), table.getHeight(),
                        table.localToScene(0, 0).getX()};
            });
            assertThat(right[0]).as("inside the pane").isLessThanOrEqualTo(right[1]);
            assertThat(right[2]).as("cells wrap").isGreaterThan(60);
            assertThat(right[3]).as("beside the prefix").isGreaterThan(40);
            String copied = onFx(() -> {
                RichTextArea transcript = (RichTextArea) pane.lookup(".chat-pane-transcript");
                transcript.selectAll();
                transcript.copy();
                transcript.clearSelection();
                return Clipboard.getSystemClipboard().getString();
            });
            assertThat(copied.lines().findFirst().orElseThrow()).endsWith(" <bob> a\tb");
            assertThat(copied).contains("short\tmany words");
        } finally {
            onFx(() -> pane.getMessages().setAll(before));
        }
    }

    // [utest->dsn~block-gaps~2]
    @Test
    void aTranscriptEndingInATableStaysAtItsEndWhenAGapChanges() throws Exception {
        List<ChatMessage> before = onFx(() -> List.copyOf(pane.getMessages()));
        try {
            onFx(() -> {
                List<ChatMessage> many = new ArrayList<>();
                for (int i = 0; i < 20; i++) {
                    many.add(new ChatMessage("bob", "one\n\n## two\n\n| a |\n|---|\n| last" + i + " |",
                            T0.plusSeconds(600L * i), INCOMING));
                }
                pane.getMessages().setAll(many);
                return null;
            });
            show(MessageLayout.MODERN);
            onFx(() -> {
                pane.setBlockGap(20);
                return null;
            });
            settle(pane);
            assertThat(onFx(() -> {
                Region table = tables().getLast();
                return text(table, "last19").localToScene(0, 0).getY() < pane.getHeight();
            })).isTrue();
        } finally {
            onFx(() -> {
                pane.setBlockGap(ChatPane.DEFAULT_BLOCK_GAP);
                return pane.getMessages().setAll(before);
            });
        }
    }

    @Test
    void aSelectionAcrossATableCopiesItsRowsWithTabs() throws Exception {
        show(MessageLayout.MODERN);
        onFx(() -> {
            ((RichTextArea) pane.lookup(".chat-pane-transcript")).selectAll();
            return null;
        });
        // The selection is drawn over the table too, without trouble.
        settle(pane);
        String copied = onFx(() -> {
            ((RichTextArea) pane.lookup(".chat-pane-transcript")).copy();
            return Clipboard.getSystemClipboard().getString();
        });
        assertThat(copied.lines()).containsSubsequence(
                "Here is the comparison:",
                "Option\tWhat it does\tCost",
                "Tabs\tcode and a link\tlow",
                "That is all.",
                "a\tb",
                "1\t2");
    }
}
