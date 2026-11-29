package org.architectonie.archi.views;

import java.io.IOException;
import java.io.OutputStream;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Display;
import java.nio.charset.StandardCharsets;

public class ViewOutputStream extends OutputStream {
    private Text textWidget;
    private StringBuilder buffer = new StringBuilder();

    public ViewOutputStream(Text textWidget) {
        this.textWidget = textWidget;
    }

    @Override
    public void write(int b) throws IOException {
        char c = (char) b;
        if (c == '\n') {
            final String message = buffer.toString();
            Display.getDefault().asyncExec(() -> {
                if (textWidget != null && !textWidget.isDisposed()) {
                    textWidget.append(message);
                }
            });
            buffer.setLength(0);
        } else {
            buffer.append(c);
        }
    }

    public void write(byte[] b, int off, int len) throws IOException {
        String message = new String(b, off, len, StandardCharsets.UTF_8);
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