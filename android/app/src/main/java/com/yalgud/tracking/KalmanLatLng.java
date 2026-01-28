package com.trackingapp;

public class KalmanLatLng {

    private static final float DEG_TO_METER = 111225f;

    private double lat;
    private double lng;
    private float variance = -1;

    private long timestamp;

    public KalmanLatLng(float qMetersPerSecond) {
        this.variance = qMetersPerSecond * qMetersPerSecond;
    }

    public void process(double lat, double lng, float accuracy, long timestamp) {

        if (accuracy < 1) accuracy = 1;

        if (variance < 0) {
            this.lat = lat;
            this.lng = lng;
            this.timestamp = timestamp;
            variance = accuracy * accuracy;
            return;
        }

        long dt = timestamp - this.timestamp;
        if (dt > 0) {
            variance += dt * variance / 1000;
            this.timestamp = timestamp;
        }

        float k = variance / (variance + accuracy * accuracy);

        this.lat += k * (lat - this.lat);
        this.lng += k * (lng - this.lng);

        variance = (1 - k) * variance;
    }

    public double getLat() {
        return lat;
    }

    public double getLng() {
        return lng;
    }
}
