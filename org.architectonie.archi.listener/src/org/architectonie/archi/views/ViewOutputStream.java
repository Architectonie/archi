package org.architectonie.archi.views;

import java.io.IOException;
import java.io.OutputStream;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Display;
import java.nio.charset.StandardCharsets;

public class ViewOutputStream extends OutputStream {
    private Text textWidget;
    private StringBuilder buffer = new StringBuilder();
    /** Lot 4H.1 (R1) — buffer de reconstitution des gros blocs découpés en chunks par PrintStream. */
    private final StringBuilder pendingBlock = new StringBuilder();
    /** Concept « ArcConsole » : si renseigné, chaque ligne est routée vers ce listener
     *  (la vue filtre/rend elle-même) au lieu d'être appendée directement au widget. */
    private java.util.function.Consumer<String> lineListener;

    public ViewOutputStream(Text textWidget) {
        this.textWidget = textWidget;
    }

    public void setLineListener(java.util.function.Consumer<String> lineListener) {
        this.lineListener = lineListener;
    }

    @Override
    public void write(int b) throws IOException {
        char c = (char) b;
        if (c == '\n') {
            final String message = buffer.toString();
            if (lineListener != null) {
                lineListener.accept(message);
            } else {
                Display.getDefault().asyncExec(() -> {
                    if (textWidget != null && !textWidget.isDisposed()) {
                        textWidget.append(message);
                    }
                });
            }
            buffer.setLength(0);
        } else {
            buffer.append(c);
        }
    }

    public void write(byte[] b, int off, int len) throws IOException {
        String message = new String(b, off, len, StandardCharsets.UTF_8);
        if (lineListener != null) {
            // Lot 4H : préserver les blocs multi-lignes (ne plus splitter sur \n) afin que la
            // vue horodate la 1ère ligne et aligne les continuations.
            // R1 (4H.1) : PrintStream découpe les GROS blocs (>8 Ko) en chunks de 8192 octets.
            // On accumule les chunks qui ne se terminent PAS par \n (milieu de gros bloc) dans
            // pendingBlock, et on n'émet le bloc complet que lorsqu'un chunk se termine par \n
            // (fin de println) — ou sur flush(). Trade-off documenté : un print() partiel sans
            // \n reste bufferisé jusqu'au prochain \n/flush (latence, pas de perte).
            pendingBlock.append(message);
            if (message.endsWith("\n")) {
                String block = pendingBlock.toString();
                pendingBlock.setLength(0);
                if (block.endsWith("\n")) {
                    block = block.substring(0, block.length() - 1); // retire le \n de println
                }
                if (!block.isEmpty()) {
                    lineListener.accept(block);
                }
            }
            return;
        }
        Display.getDefault().asyncExec(() -> {
            if (textWidget != null && !textWidget.isDisposed()) {
                textWidget.append(message);
            }
        });
    }

    /** Lot 4H.1 (R1) — émet le bloc bufferisé restant (print() partiels, fin de flux). */
    @Override
    public void flush() throws IOException {
        if (lineListener != null && pendingBlock.length() > 0) {
            String block = pendingBlock.toString();
            pendingBlock.setLength(0);
            if (block.endsWith("\n")) {
                block = block.substring(0, block.length() - 1);
            }
            if (!block.isEmpty()) {
                lineListener.accept(block);
            }
        }
    }

    @Override
    public void write(byte[] b) throws IOException {
        write(b, 0, b.length);
    }
}