package com.alertslider.macro.shizuku;

oneway interface ISliderCaptureCallback {
    /** The slider moved. The device doesn't say where to. */
    void onMoved(long elapsedRealtimeNanos);
    void onLost();
}
