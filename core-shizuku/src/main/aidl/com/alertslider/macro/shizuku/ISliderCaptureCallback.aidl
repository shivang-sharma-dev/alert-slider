package com.alertslider.macro.shizuku;

oneway interface ISliderCaptureCallback {
    /** 1 = top, 2 = middle, 3 = bottom. The first call reports where the slider already is. */
    void onPosition(int position);
    void onLost();
}
