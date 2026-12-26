# Changelog

All notable changes to ChatPane are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- **On Maven Central** as `org.jabref:chatpane`; `0.1.0-SNAPSHOT` in the snapshot repository after every push to `main`.
- **`ChatPane`**, a JavaFX control showing a chat conversation in one of three layouts: talk bubbles left and right (`BUBBLES`), one line per message (`IRC`), or message by message with one header per group (`MODERN`). The layout can be switched at any time, from code or from CSS (`-cp-message-layout`).
- **Selectable message text**: select and copy with the standard context menu and shortcuts, as in any JavaFX text field.
- **Looks native in any theme**: the pane has no colors of its own and takes them from the application's JavaFX theme; the README's CSS reference lists every hook for restyling.
- **Named Java module** `org.jabref.chatpane`.
- **Demo application** with a sample conversation, a toggle per layout and an input line (`gradlew :demo:run`).
- **IRC and modern as one document**: select across messages and copy a stretch of conversation as a plain-text log (`15:34 <bob> text`). Uses JavaFX's incubator `RichTextArea`; an incoming message keeps your selection. The bubble layout is unchanged.
- **Demo: light, dark and system theme** toggle at the top right; the window decorations follow.
- **Markdown message bodies** in every layout: `ChatPane.setMessageRenderer(MessageRenderer.markdown())` — headings, emphasis, code, links, lists, quotes (commonmark-java). Plain text stays the default, and an application can plug in its own renderer.
- **Clickable links**: `ChatPane.setLinkHandler(…)` is called with a link's target; the demo opens it in the browser.
- **Context menu entries for links**: `ChatPane.setLinkMenuItems(…)` is asked with a link's target and returns what its context menu starts with; the demo offers *Copy link*.
- **Demo: plain/Markdown toggle**, and a sample message showing what Markdown does.
- **Message actions**: `ChatPane.getMessageActions()` — each action in the message's context menu (every layout) and as buttons next to the message under the pointer (beside a bubble, at the right of a transcript line), limited to the messages it fits (`onlyFor`).
- **Message actions**: `ChatPane.getMessageActions()` — each action in the message's context menu (every layout) and as a button next to a bubble under the pointer, limited to the messages it fits. Like a `MenuItem`, an action has properties (`text`, `graphic`, `disable`, `visible`, style classes) that its menu items and buttons follow while shown.
- **Message status** `SENT`, `PENDING`, `ERROR` (`ChatMessage.Status`), shown without colors of its own and exposed to CSS.
- **Markdown tables**: a pipe table is laid out in columns in every layout, cells wrapping where it is wider than its bubble or the pane; a selection across it copies its rows with tabs between the cells. An own renderer builds one with `TextLine.table(…)`.
- **Space between blocks is settable**: `-cp-block-gap` and `-cp-heading-gap` (or `ChatPane.setBlockGap`/`setHeadingGap`) set the space above a paragraph, list or code block and above a heading inside a message.
- **Live updates**: replacing a message updates it in place — a generated answer can grow while the user reads and selects.
- **Full date and time** as a tooltip on a bubble's time.
- **Demo: a pretend assistant** answers each message the way an AI chat does, with *Delete* and *Retry*; *Retry* is greyed out while an answer is being written.
- **Localizable texts**: `ChatPane.setTextLocalizer(…)` translates the pane's own texts (the context menu's *Copy* and *Select All*); JabRef can pass `Localization::lang`.
- **Time format as a pane property**: `ChatPane.timeFormatterProperty()` sets how times read, in every layout alike.
- **Find in the conversation**: `ChatPane.setFindQuery(…)` highlights every occurrence in the message texts, in every layout, and scrolls to the current one; `findNext()`/`findPrevious()` step through them. The demo has a find bar on <kbd>Ctrl</kbd> + <kbd>F</kbd>.
- **Syntax highlighting hook for code blocks**: `MessageRenderer.markdown(CodeHighlighter)` hands each code block with its language to the application's highlighter and styles its tokens as `token-<type>`; colors come from the application's stylesheet. The demo highlights JSON.

### Changed

- **`TextSpan` has a fourth component**, `token` (the code token type); the three-part constructor still works.
- **`ChatMessage` takes a `Direction`** (`INCOMING`, `OUTGOING`) instead of a `boolean outgoing`; `MessageLayout.pseudoClassName()` is now `cssName()`, like `Direction.cssName()`.

### Fixed

- **Bubbles: the mouse wheel scrolls smoothly on Windows**: one notch moves the conversation a few lines; it jumped by three bubbles, or more than a third of the view, before.
- **The bubble list no longer jumps while an answer grows**: with every new word the newest bubble shrank to one line for a frame and grew back, shaking the whole list.
- **Deleting a message keeps your place**: the conversation no longer jumps to the end; in every layout the messages you look at stay where they are.
- **Bubbles no longer flicker while an answer grows**: in a short pane the newest bubble was cut off a pulse after every change and jumped back, many times a second; the list now stays at the end until you scroll away.
- **IRC and modern are styled when first shown**: they no longer appear unstyled (italic, no colors, overlapping lines) until the text format is switched.
- **Switching the theme no longer crashes** with "duplicate children added", and IRC and modern follow the new theme's colors.

- **Selected text in a bubble is visible**: selecting in your own (accent-colored) bubble no longer paints the selection in the same color.
- **Times readable in dark themes**: message times use the dimmed text color instead of a fixed dark gray.
- **Long conversations in IRC and modern stay light**: the transcript builds only the lines on screen; 100 000 messages take about 6 MB instead of 107 MB.
- **Bubble text behaves like the transcript**: a bubble's body is a read-only rich-text area now, with the same selection, context menu, styles and links as IRC and modern.
- **Bubbles keep your selection**: a new message no longer scrolls the bubble layout away while you have text selected in it, as IRC and modern already did.

[Unreleased]: https://github.com/calixtus/chatpane/commits/main
