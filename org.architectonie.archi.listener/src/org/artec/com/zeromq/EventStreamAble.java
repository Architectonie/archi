package org.artec.com.zeromq;
public interface EventStreamAble {
    void startStream();
    void stopStream();
    void emit(long timestamp, String topic, String value);
}
