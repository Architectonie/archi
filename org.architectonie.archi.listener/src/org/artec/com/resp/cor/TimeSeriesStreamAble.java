package org.artec.com.resp.cor;

import org.artec.com.zeromq.EventStreamAble;

/**
 * Port hexagonal pour un flux de séries temporelles.
 * Définition minimale pour commencer.
 */
public interface TimeSeriesStreamAble extends EventStreamAble {

	public void subscribe(TimeSeriesHandler firstHandler);
}
