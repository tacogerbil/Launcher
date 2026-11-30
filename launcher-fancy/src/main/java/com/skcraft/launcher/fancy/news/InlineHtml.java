package com.skcraft.launcher.fancy.news;

import org.commonmark.node.Code;
import org.commonmark.node.Emphasis;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.Image;
import org.commonmark.node.Link;
import org.commonmark.node.Node;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.StrongEmphasis;
import org.commonmark.node.Text;

import java.util.Locale;

/** Pure: turns the inline Markdown nodes under a block into escaped, minimal HTML (b, i, tt, br, a). */
final class InlineHtml {

    private InlineHtml() {
    }

    /** Converts the children of {@code parent}; anything unknown (inline HTML, etc.) is skipped. */
    static String of(Node parent) {
        StringBuilder out = new StringBuilder();
        for (Node n = parent.getFirstChild(); n != null; n = n.getNext()) {
            append(out, n);
        }
        return out.toString().trim();
    }

    /** The visible text under a node with no markup, not escaped. */
    static String plainText(Node parent) {
        StringBuilder out = new StringBuilder();
        collectPlain(out, parent);
        return out.toString().trim();
    }

    private static void append(StringBuilder out, Node n) {
        if (n instanceof Text) {
            out.append(escape(((Text) n).getLiteral()));
        } else if (n instanceof SoftLineBreak) {
            out.append(' ');
        } else if (n instanceof HardLineBreak) {
            out.append("<br>");
        } else if (n instanceof Code) {
            out.append("<tt>").append(escape(((Code) n).getLiteral())).append("</tt>");
        } else if (n instanceof StrongEmphasis) {
            out.append("<b>").append(of(n)).append("</b>");
        } else if (n instanceof Emphasis) {
            out.append("<i>").append(of(n)).append("</i>");
        } else if (n instanceof Link) {
            appendLink(out, (Link) n);
        } else if (n instanceof Image) {
            out.append(escape(plainText(n)));
        }
    }

    private static void appendLink(StringBuilder out, Link link) {
        String inner = of(link);
        if (isSafeUrl(link.getDestination())) {
            out.append("<a href=\"").append(escape(link.getDestination())).append("\">").append(inner).append("</a>");
        } else {
            out.append(inner);
        }
    }

    private static void collectPlain(StringBuilder out, Node parent) {
        for (Node n = parent.getFirstChild(); n != null; n = n.getNext()) {
            if (n instanceof Text) {
                out.append(((Text) n).getLiteral());
            } else if (n instanceof Code) {
                out.append(((Code) n).getLiteral());
            } else if (n instanceof SoftLineBreak || n instanceof HardLineBreak) {
                out.append(' ');
            } else {
                collectPlain(out, n);
            }
        }
    }

    /** Only http, https and mailto links are kept; everything else is shown as plain text. */
    static boolean isSafeUrl(String url) {
        String lower = url == null ? "" : url.trim().toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("mailto:");
    }

    /** Escapes text for use in HTML content and attribute values. */
    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
