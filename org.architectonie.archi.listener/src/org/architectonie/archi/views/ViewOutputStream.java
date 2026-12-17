package org.architectonie.archi.views;

import java.io.IOException;
import java.io.OutputStream;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Display;
import java.nio.charset.StandardCharsets;

public class ViewOutputStream extends OutputStream {
    private Text textWidget;
    private StringBuilder buffer = new StringBuilder();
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
            for (String line : message.split("\n", -1)) {
                if (!line.isEmpty()) {
                    lineListener.accept(line);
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

    @Override
    public void write(byte[] b) throws IOException {
        write(b, 0, b.length);
    }
}