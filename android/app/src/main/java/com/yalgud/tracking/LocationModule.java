// package com.trackingapp;

// import android.content.Intent;
// import android.os.Build;

// import androidx.core.content.ContextCompat;

// import com.facebook.react.bridge.ReactApplicationContext;
// import com.facebook.react.bridge.ReactContextBaseJavaModule;
// import com.facebook.react.bridge.ReactMethod;

// public class LocationModule extends ReactContextBaseJavaModule {

//     private final ReactApplicationContext context;

//     public LocationModule(ReactApplicationContext context) {
//         super(context);
//         this.context = context;
//     }

//     @Override
//     public String getName() {
//         return "LocationModule";
//     }

//     @ReactMethod
//     public void startService() {
//         Intent intent = new Intent(context, LocationService.class);

//         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//             ContextCompat.startForegroundService(context, intent);
//         } else {
//             context.startService(intent);
//         }
//     }

//     @ReactMethod
//     public void stopService() {
//         Intent intent = new Intent(context, LocationService.class);
//         context.stopService(intent);
//     }
// }

package com.trackingapp;

import android.content.Intent;
import android.os.Build;
import androidx.core.content.ContextCompat;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactContextBaseJavaModule;
import com.facebook.react.bridge.ReactMethod;

public class LocationModule extends ReactContextBaseJavaModule {

    private final ReactApplicationContext context;

    public LocationModule(ReactApplicationContext context) {
        super(context);
        this.context = context;
    }

    @Override
    public String getName() {
        return "LocationModule";
    }

    @ReactMethod
   
public void startTracking(int supervisorCode, int salesRouteCode) {
    Intent intent = new Intent(context, LocationService.class);
    intent.setAction("START");
    intent.putExtra("SUPERVISOR_CODE", supervisorCode);
    intent.putExtra("SALES_ROUTE_CODE", salesRouteCode);

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        ContextCompat.startForegroundService(context, intent);
    } else {
        context.startService(intent);
    }
}

    @ReactMethod
    public void stopTracking() {
        Intent intent = new Intent(context, LocationService.class);
        intent.setAction("STOP");
        context.startService(intent);
    }
}
