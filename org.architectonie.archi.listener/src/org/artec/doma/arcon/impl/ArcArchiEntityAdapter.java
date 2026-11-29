package org.artec.doma.arcon.impl;

import org.artec.doma.arcon.abs.IArcLightOn;


public class ArcArchiEntityAdapter extends MarkerAdapter {

    private IArcLightOn arcAbstractOn;

    public ArcArchiEntityAdapter(String defaultMarker, IArcLightOn arcAbstractOn) {
        super(defaultMarker);
        this.arcAbstractOn = arcAbstractOn;
    }

    public IArcLightOn getArcLightOn() {
        return arcAbstractOn;
    }

    public void setArcLightOn(IArcLightOn arcAbstractOn) {
        this.arcAbstractOn = arcAbstractOn;
    }

    @Override
    public boolean isAdapterForType(Object type) {
        return type == ArcArchiEntityAdapter.class || super.isAdapterForType(type);
    }
}