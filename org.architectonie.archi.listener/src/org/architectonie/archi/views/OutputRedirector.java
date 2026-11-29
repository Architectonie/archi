package org.architectonie.archi.views;

import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Display;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class OutputRedirector extends Thread {
    private InputStream inputStream;
    private Text textWidget;

    public OutputRedirector(InputStream inputStream, Text textWidget) {
        this.inputStream = inputStream;
        this.textWidget = textWidget;
    }

    @Override
    public void run() {
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                final String finalLine = line;
                Display.getDefault().asyncExec(() -> {
                    if (!textWidget.isDisposed()) {
                        textWidget.append(finalLine + "\n");
                    }
                });
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
