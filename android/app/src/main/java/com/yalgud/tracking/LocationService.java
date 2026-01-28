


// package com.trackingapp;

// import android.Manifest;
// import android.app.*;
// import android.content.Intent;
// import android.content.SharedPreferences;
// import android.content.pm.PackageManager;
// import android.location.Location;
// import android.os.*;
// import android.util.Log;

// import androidx.core.app.NotificationCompat;
// import androidx.core.content.ContextCompat;

// import com.google.android.gms.location.*;

// import org.json.JSONObject;

// import java.io.OutputStream;
// import java.net.HttpURLConnection;
// import java.net.URL;
// import java.time.LocalDate;

// public class LocationService extends Service {

//     private static final String TAG = "TRACK_ANDROID";
//     private static final String API_URL =
//             "http://193.203.161.210:8002/api/tracking/event";

//     // ===== CONFIG =====
//     private static final long GPS_INTERVAL  = 10_000;
//     private static final long TURN_INTERVAL = 60_000;
//     private static final long STOP_TIME     = 3 * 60 * 1000;
//     private static final float STOP_RADIUS  = 15f;
//     private static final float STOP_SPEED   = 0.5f;

//     // ===== PREFS =====
//     private static final String PREFS = "tracking_prefs";
//     private static final String KEY_SUP = "SUPERVISOR_CODE";
//     private static final String KEY_ROUTE = "SALES_ROUTE_CODE";
//     private static final String KEY_ACTIVE = "TRACKING_ACTIVE";

//     private FusedLocationProviderClient fusedClient;
//     private LocationCallback callback;
//     private SharedPreferences prefs;

//     private int supervisorCode;
//     private int salesRouteCode;

//     private boolean started;
//     private boolean stopSent;

//     private long lastTurnTime;
//     private long stopStartTime;

//     private Location lastLocation;

//     // =====================================================
//     @Override
//     public void onCreate() {
//         super.onCreate();

//         fusedClient = LocationServices.getFusedLocationProviderClient(this);
//         prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

//         // 🔥 ALWAYS restore from prefs
//         supervisorCode = prefs.getInt(KEY_SUP, 0);
//         salesRouteCode = prefs.getInt(KEY_ROUTE, 0);
//         started = prefs.getBoolean(KEY_ACTIVE, false);

//         Log.d(TAG, "SERVICE CREATED | sup=" + supervisorCode +
//                 " route=" + salesRouteCode +
//                 " active=" + started);
//     }

//     // =====================================================
//     @Override
//     public int onStartCommand(Intent intent, int flags, int startId) {

//         if (intent == null) return START_STICKY;

//         String action = intent.getAction();
//         Log.d(TAG, "ACTION = " + action);

//         // ✅ ONLY START is allowed to read intent extras
//         if ("START".equals(action)) {

//             int sup = intent.getIntExtra(KEY_SUP, 0);
//             int route = intent.getIntExtra(KEY_ROUTE, 0);

//             if (sup <= 0 || route <= 0) {
//                 Log.e(TAG, "START BLOCKED – invalid IDs");
//                 return START_STICKY;
//             }

//             supervisorCode = sup;
//             salesRouteCode = route;

//             // 🔒 Persist session
//             prefs.edit()
//                     .putInt(KEY_SUP, supervisorCode)
//                     .putInt(KEY_ROUTE, salesRouteCode)
//                     .putBoolean(KEY_ACTIVE, true)
//                     .apply();

//             startForeground(1, createNotification());
//             startTracking();
//         }

//         // ❗ STOP MUST IGNORE INTENT EXTRAS
//         if ("STOP".equals(action)) {
//             stopTracking();
//         }

//         return START_STICKY;
//     }

//     // =====================================================
//     private void startTracking() {

//         if (ContextCompat.checkSelfPermission(
//                 this, Manifest.permission.ACCESS_FINE_LOCATION)
//                 != PackageManager.PERMISSION_GRANTED) return;

//         LocationRequest request = new LocationRequest.Builder(
//                 Priority.PRIORITY_HIGH_ACCURACY,
//                 GPS_INTERVAL
//         ).build();

//         callback = new LocationCallback() {
//             @Override
//             public void onLocationResult(LocationResult result) {

//                 Location loc = result.getLastLocation();
//                 if (loc == null || loc.getAccuracy() > 50) return;

//                 lastLocation = loc;
//                 handleLocation(loc);
//             }
//         };

//         fusedClient.requestLocationUpdates(
//                 request, callback, Looper.getMainLooper());

//         Log.d(TAG, "TRACKING STARTED");
//     }

//     // =====================================================
//     private void handleLocation(Location loc) {

//         long now = System.currentTimeMillis();

//         // ▶ START (once)
//         if (!started) {
//             sendEvent("START", loc, 0);
//             started = true;
//             lastTurnTime = now;

//             prefs.edit().putBoolean(KEY_ACTIVE, true).apply();

//             Log.d(TAG, "START SENT");
//             return;
//         }

//         // 🔒 Block if session inactive
//         if (!prefs.getBoolean(KEY_ACTIVE, false)) return;

//         // ▶ TURN every 1 min
//         if (!stopSent && now - lastTurnTime >= TURN_INTERVAL) {
//             sendEvent("TURN", loc, 0);
//             lastTurnTime = now;
//             Log.d(TAG, "TURN SENT");
//         }

//         // ▶ AUTO STOP
//         float speed = loc.hasSpeed() ? loc.getSpeed() : 0f;
//         float distance = lastLocation.distanceTo(loc);

//         if (speed < STOP_SPEED && distance < STOP_RADIUS) {

//             if (stopStartTime == 0) stopStartTime = now;

//             if (!stopSent && now - stopStartTime >= STOP_TIME) {
//                 long mins = (now - stopStartTime) / 60000;
//                 sendEvent("STOP", loc, mins);
//                 stopSent = true;
//                 Log.d(TAG, "STOP SENT");
//             }

//         } else {
//             stopStartTime = 0;
//             stopSent = false;
//         }
//     }

//     // =====================================================
//     private void stopTracking() {

//         if (callback != null)
//             fusedClient.removeLocationUpdates(callback);

//         // 🔥 LOAD ONLY FROM PREFS (NEVER INTENT)
//         supervisorCode = prefs.getInt(KEY_SUP, 0);
//         salesRouteCode = prefs.getInt(KEY_ROUTE, 0);

//         if (supervisorCode > 0 && salesRouteCode > 0 && lastLocation != null) {
//             sendEvent("END", lastLocation, 0);
//             Log.d(TAG, "END SENT");
//         } else {
//             Log.e(TAG, "END BLOCKED – missing persisted session");
//         }

//         // clear session
//         prefs.edit().putBoolean(KEY_ACTIVE, false).apply();

//         stopForeground(true);
//         stopSelf();
//     }

//     // =====================================================
//     private void sendEvent(String type, Location loc, long stopMinutes) {

//         new Thread(() -> {
//             try {
//                 JSONObject payload = new JSONObject();
//                 payload.put("SalesRouteCode", salesRouteCode);
//                 payload.put("SupervisorCode", supervisorCode);
//                 payload.put("TripDate", LocalDate.now().toString());
//                 payload.put("EventType", type);
//                 payload.put("EventTime", System.currentTimeMillis());
//                 payload.put("StopDurationMinutes", stopMinutes);

//                 JSONObject location = new JSONObject();
//                 location.put("lat", loc.getLatitude());
//                 location.put("lng", loc.getLongitude());
//                 payload.put("Location", location);

//                 Log.d(TAG, "SENDING → " + payload);

//                 HttpURLConnection conn =
//                         (HttpURLConnection) new URL(API_URL).openConnection();
//                 conn.setRequestMethod("POST");
//                 conn.setRequestProperty("Content-Type", "application/json");
//                 conn.setDoOutput(true);

//                 OutputStream os = conn.getOutputStream();
//                 os.write(payload.toString().getBytes("UTF-8"));
//                 os.close();

//                 Log.d(TAG, "SERVER RESPONSE = " + conn.getResponseCode());
//                 conn.disconnect();

//             } catch (Exception e) {
//                 Log.e(TAG, "SEND ERROR", e);
//             }
//         }).start();
//     }

//     private Notification createNotification() {

//         String channelId = "tracking_channel";

//         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//             NotificationChannel channel = new NotificationChannel(
//                     channelId,
//                     "Tracking",
//                     NotificationManager.IMPORTANCE_LOW);
//             getSystemService(NotificationManager.class)
//                     .createNotificationChannel(channel);
//         }

//         return new NotificationCompat.Builder(this, channelId)
//                 .setContentTitle("Tracking Active")
//                 .setSmallIcon(android.R.drawable.ic_menu_mylocation)
//                 .setOngoing(true)
//                 .build();
//     }

//     @Override
//     public IBinder onBind(Intent intent) {
//         return null;
//     }
// }
















package com.trackingapp;

import android.Manifest;
import android.app.*;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.*;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.*;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;

public class LocationService extends Service {

    private static final String TAG = "TRACK_ANDROID";
    private static final String API_URL =
            "http://193.203.161.210:8002/api/tracking/event";

    // ================= CONFIG =================
    private static final long GPS_INTERVAL  = 10_000;       // 10 sec
    private static final long TURN_INTERVAL = 60_000;       // 1 min
    private static final long STOP_TIME     = 5 * 60 * 1000;// 5 min
    private static final float STOP_RADIUS  = 15f;
    private static final float STOP_SPEED   = 0.5f;

    // ================= PREFS =================
    private static final String PREFS = "tracking_prefs";
    private static final String KEY_SUP = "SUPERVISOR_CODE";
    private static final String KEY_ROUTE = "SALES_ROUTE_CODE";
    private static final String KEY_ACTIVE = "TRACKING_ACTIVE";

    private FusedLocationProviderClient fusedClient;
    private LocationCallback callback;
    private SharedPreferences prefs;

    // 🔥 BACKGROUND THREAD (CRITICAL)
    private HandlerThread locationThread;
    private Handler locationHandler;

    private int supervisorCode;
    private int salesRouteCode;

    private boolean started = false;
    private boolean stopSent = false;

    private long lastTurnTime = 0;
    private long stopStartTime = 0;

    private Location lastLocation;
    private Location stopAnchor;
    private boolean stopAnchorLocked = false;

    // =====================================================
    @Override
    public void onCreate() {
        super.onCreate();

        Log.d(TAG, "SERVICE CREATED");

        fusedClient = LocationServices.getFusedLocationProviderClient(this);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        // 🔥 Background thread for GPS
        locationThread = new HandlerThread("LocationThread");
        locationThread.start();
        locationHandler = new Handler(locationThread.getLooper());
    }

    // =====================================================
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        if (intent == null) return START_STICKY;

        String action = intent.getAction();
        Log.d(TAG, "ACTION = " + action);

        if ("START".equals(action)) {

            supervisorCode = intent.getIntExtra(KEY_SUP, 0);
            salesRouteCode = intent.getIntExtra(KEY_ROUTE, 0);

            if (supervisorCode <= 0 || salesRouteCode <= 0) {
                Log.e(TAG, "INVALID START PARAMS");
                return START_STICKY;
            }

            prefs.edit()
                    .putInt(KEY_SUP, supervisorCode)
                    .putInt(KEY_ROUTE, salesRouteCode)
                    .putBoolean(KEY_ACTIVE, true)
                    .apply();

            startForeground(1, createNotification());
            startTracking();
        }

        if ("STOP".equals(action)) {
            stopTracking();
        }

        return START_STICKY;
    }

    // =====================================================
    private void startTracking() {

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            Log.e(TAG, "LOCATION PERMISSION DENIED");
            return;
        }

        LocationRequest request = new LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY,
                GPS_INTERVAL
        ).build();

        callback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult result) {

                Log.d(TAG, "GPS CALLBACK FIRED");

                Location loc = result.getLastLocation();
                if (loc == null) {
                    Log.e(TAG, "LOCATION NULL");
                    return;
                }

                Log.d(TAG, "LOCATION → " +
                        loc.getLatitude() + "," + loc.getLongitude() +
                        " acc=" + loc.getAccuracy());

                if (loc.getAccuracy() > 50) return;

                handleLocation(loc);
            }
        };

        // 🔥 CRITICAL CHANGE (HandlerThread)
        fusedClient.requestLocationUpdates(
                request,
                callback,
                locationHandler.getLooper()
        );

        Log.d(TAG, "TRACKING STARTED (GPS REQUEST REGISTERED)");
    }

    // =====================================================
    private void handleLocation(Location loc) {

        long now = System.currentTimeMillis();

        if (!started) {
            Log.d(TAG, "START EVENT");
            sendEvent("START", loc, 0);
            started = true;
            lastTurnTime = now;
            lastLocation = loc;
            return;
        }

        float speed = loc.hasSpeed() ? loc.getSpeed() : 0f;

        // -------- STOP LOGIC --------
        if (speed < STOP_SPEED) {

            if (!stopAnchorLocked) {
                stopAnchor = loc;
                stopAnchorLocked = true;
                stopStartTime = now;
                Log.d(TAG, "STOP ANCHOR LOCKED");
            }

            if (!stopSent && now - stopStartTime >= STOP_TIME) {
                long mins = (now - stopStartTime) / 60000;
                Log.d(TAG, "STOP EVENT (" + mins + " mins)");
                sendEvent("STOP", stopAnchor, mins);
                stopSent = true;
            }
            return;
        }

        // -------- MOVING --------
        stopAnchorLocked = false;
        stopSent = false;
        stopStartTime = 0;

        if (now - lastTurnTime >= TURN_INTERVAL) {
            Log.d(TAG, "TURN EVENT");
            sendEvent("TURN", loc, 0);
            lastTurnTime = now;
        }

        lastLocation = loc;
    }

    // =====================================================
    private void stopTracking() {

        Log.d(TAG, "STOP TRACKING");

        if (callback != null)
            fusedClient.removeLocationUpdates(callback);

        Location endLoc = lastLocation != null ? lastLocation : stopAnchor;

        if (endLoc != null) {
            Log.d(TAG, "END EVENT");
            sendEvent("END", endLoc, 0);
        }

        prefs.edit().putBoolean(KEY_ACTIVE, false).apply();

        stopForeground(true);
        stopSelf();
    }

    // =====================================================
    private void sendEvent(String type, Location loc, long stopMinutes) {

        new Thread(() -> {
            try {
                JSONObject payload = new JSONObject();
                payload.put("SalesRouteCode", salesRouteCode);
                payload.put("SupervisorCode", supervisorCode);
                payload.put("TripDate", LocalDate.now().toString());
                payload.put("EventType", type);
                payload.put("EventTime", System.currentTimeMillis());
                payload.put("StopDurationMinutes", stopMinutes);

                JSONObject location = new JSONObject();
                location.put("lat", loc.getLatitude());
                location.put("lng", loc.getLongitude());
                payload.put("Location", location);

                Log.d(TAG, "API SEND → " + payload);

                HttpURLConnection conn =
                        (HttpURLConnection) new URL(API_URL).openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                os.write(payload.toString().getBytes("UTF-8"));
                os.close();

                Log.d(TAG, "SERVER RESPONSE = " + conn.getResponseCode());
                conn.disconnect();

            } catch (Exception e) {
                Log.e(TAG, "API ERROR", e);
            }
        }).start();
    }

    // =====================================================
    private Notification createNotification() {

        String channelId = "tracking_channel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId,
                    "Tracking",
                    NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class)
                    .createNotificationChannel(channel);
        }

        return new NotificationCompat.Builder(this, channelId)
                .setContentTitle("Tracking Active")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setOngoing(true)
                .build();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
