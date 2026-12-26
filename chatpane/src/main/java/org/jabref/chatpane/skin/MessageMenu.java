package org.jabref.chatpane.skin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.text.Text;

import jfx.incubator.scene.control.richtext.RichTextArea;
import jfx.incubator.scene.control.richtext.SelectionSegment;

import org.jspecify.annotations.Nullable;

import org.jabref.chatpane.ChatMessage;
import org.jabref.chatpane.ChatPane;
import org.jabref.chatpane.MessageAction;

/// The context menu of message text, the same in every layout: *Copy* and *Select All* (what the
/// area's own menu offers a read-only text), then the pane's [MessageAction]s for the message
/// under the pointer, following their properties while the menu is open. On a link, the
/// application's entries for it ([ChatPane#linkMenuItemsProperty()]) come first.
///
/// Replaces the area's default menu: the area shows its own only while it has neither a context
/// menu nor a context-menu handler.
// [impl->dsn~message-actions~4]
// [impl->dsn~link-menu~1]
final class MessageMenu {

    private MessageMenu() {
    }

    /// Installs the menu on `area`; `messageAt` tells which message a request points at (`null`:
    /// none, only *Copy* and *Select All*).
    static void install(RichTextArea area, RenderContext context,
            Function<ContextMenuEvent, @Nullable ChatMessage> messageAt) {
        ContextMenu menu = new ContextMenu();
        menu.getStyleClass().add("message-menu");
        area.setOnContextMenuRequested(event -> {
            menu.getItems().setAll(items(area, context, messageAt.apply(event),
                    linkUnder(area, event)));
            menu.show(area, event.getScreenX(), event.getScreenY());
            event.consume();
        });
    }

    /// The target of the link a request points at: a link in a table cell carries it itself
    /// ([TableGrid]), any other is found by its position.
    private static @Nullable String linkUnder(RichTextArea area, ContextMenuEvent event) {
        return event.getTarget() instanceof Text cell && cell.getUserData() instanceof String target
                ? target
                : LinkInteraction.linkAt(area, event.getScreenX(), event.getScreenY());
    }

    /// The items for `message` and the target of the link under the pointer (package-private for
    /// the UI test).
    static List<MenuItem> items(RichTextArea area, RenderContext context, @Nullable ChatMessage message,
            @Nullable String link) {
        MenuItem copy = new MenuItem(context.localize(ChatPane.TEXT_COPY));
        SelectionSegment selection = area.getSelection();
        copy.setDisable(selection == null || selection.isCollapsed());
        copy.setOnAction(_ -> area.copy());
        MenuItem selectAll = new MenuItem(context.localize(ChatPane.TEXT_SELECT_ALL));
        selectAll.setOnAction(_ -> area.selectAll());
        List<MenuItem> items = new ArrayList<>();
        if (link != null) {
            items.addAll(context.linkMenuItems(link));
            if (!items.isEmpty()) {
                items.add(new SeparatorMenuItem());
            }
        }
        items.addAll(List.of(copy, selectAll));
        if (message != null) {
            List<MessageAction> actions = context.actionsFor(message);
            if (!actions.isEmpty()) {
                SeparatorMenuItem separator = new SeparatorMenuItem();
                separator.visibleProperty().bind(ActionControls.anyVisible(actions));
                items.add(separator);
            }
            for (MessageAction action : actions) {
                items.add(ActionControls.menuItem(action, message));
            }
        }
        return items;
    }
}
