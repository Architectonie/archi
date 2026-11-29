package org.architectonie.archi.views;

import java.util.logging.Handler;
import java.util.logging.LogRecord;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.Display;

public class ViewLogHandler extends Handler {
    private Text textWidget;

    public ViewLogHandler(Text textWidget) {
        this.textWidget = textWidget;
    }

    @Override
    public void publish(LogRecord record) {
        String message = String.format(
            "%1$tY-%1$tm-%1$td %1$tH:%1$tM:%1$tS.%1$tL [My Plugin] %-5s %s - %s%n",
            record.getMillis(),
            record.getLevel(),
            record.getLoggerName(),
            record.getMessage()
        );

        Display.getDefault().asyncExec(() -> {
            if (!textWidget.isDisposed()) {
                textWidget.append(message);
            }
        });
    }

    @Override
    public void flush() {}

    @Override
    public void close() throws SecurityException {}
}