// import React, { useEffect, useState } from "react";
// import {
//   View,
//   Text,
//   TouchableOpacity,
//   StyleSheet,
//   NativeModules,
//   PermissionsAndroid,
//   Platform,
// } from "react-native";

// import AsyncStorage from "@react-native-async-storage/async-storage";

// const { LocationModule } = NativeModules;

// export default function DashboardScreen() {
//   const [supervisorCode, setSupervisorCode] = useState("");
//   const [salesRouteCode, setSalesRouteCode] = useState("");
//   const [userName, setUserName] = useState("");

//   /* =========================
//      📥 LOAD ASYNC STORAGE
//   ========================== */
//   useEffect(() => {
//     const loadStoredData = async () => {
//       try {
//         const [
//           supCode,
//           routeCode,
//           name,
//           token,
//         ] = await AsyncStorage.multiGet([
//           "SUPERVISOR_CODE",
//           "SALES_ROUTE_CODE",
//           "USER_NAME",
//           "JWT_TOKEN",
//         ]);

//         const supervisor = supCode[1];
//         const route = routeCode[1];
//         const user = name[1];
//         const jwt = token[1];

//         /* 🔍 CONSOLE LOGS (DEBUG) */
//         console.log("📦 DASHBOARD STORAGE DATA");
//         console.log("👤 SUPERVISOR_CODE:", supervisor);
//         console.log("🛣 SALES_ROUTE_CODE:", route);
//         console.log("🧑 USER_NAME:", user);
//         console.log("🔑 JWT_TOKEN:", jwt);

//         setSupervisorCode(supervisor || "");
//         setSalesRouteCode(route || "");
//         setUserName(user || "");

//       } catch (error) {
//         console.log("❌ STORAGE READ ERROR:", error);
//       }
//     };

//     loadStoredData();
//   }, []);

//   /* =========================
//      📍 LOCATION PERMISSION
//   ========================== */
//   const requestPermission = async () => {
//     if (Platform.OS === "android") {
//       const res = await PermissionsAndroid.request(
//         PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION
//       );
//       console.log("[JS] LOCATION PERMISSION:", res);
//     }
//   };

//   /* =========================
//      ▶️ START SERVICE
//   ========================== */
//   const start = async () => {
//     await requestPermission();

//     console.log("▶️ START TRACKING");
//     console.log("Using SupervisorCode:", supervisorCode);
//     console.log("Using SalesRouteCode:", salesRouteCode);

//     LocationModule.startService();
//   };

//   /* =========================
//      ⏹ STOP SERVICE
//   ========================== */
//   const stop = () => {
//     console.log("⏹ STOP TRACKING");
//     LocationModule.stopService();
//   };

//   return (
//     <View style={styles.container}>
//       <Text style={styles.title}>Tracking Dashboard</Text>

//       {/* 🔍 SHOW STORED DATA */}
//       <Text style={styles.info}>👤 {userName}</Text>
//       <Text style={styles.info}>Supervisor Code: {supervisorCode}</Text>
//       <Text style={styles.info}>Route Code: {salesRouteCode}</Text>

//       <TouchableOpacity style={styles.startBtn} onPress={start}>
//         <Text style={styles.text}>START</Text>
//       </TouchableOpacity>

//       <TouchableOpacity style={styles.stopBtn} onPress={stop}>
//         <Text style={styles.text}>STOP</Text>
//       </TouchableOpacity>
//     </View>
//   );
// }

// /* =========================
//    🎨 STYLES (UNCHANGED)
// ========================= */
// const styles = StyleSheet.create({
//   container: {
//     flex: 1,
//     backgroundColor: "#020617",
//     justifyContent: "center",
//     alignItems: "center",
//   },
//   title: {
//     color: "#fff",
//     fontSize: 24,
//     marginBottom: 20,
//   },
//   info: {
//     color: "#cbd5f5",
//     fontSize: 16,
//     marginBottom: 6,
//   },
//   startBtn: {
//     backgroundColor: "green",
//     padding: 16,
//     width: 200,
//     alignItems: "center",
//     borderRadius: 12,
//     marginBottom: 20,
//     marginTop: 20,
//   },
//   stopBtn: {
//     backgroundColor: "red",
//     padding: 16,
//     width: 200,
//     alignItems: "center",
//     borderRadius: 12,
//   },
//   text: {
//     color: "#fff",
//     fontWeight: "bold",
//     fontSize: 18,
//   },
// });

import React, { useEffect, useState } from "react";
import {
  View,
  Text,
  TouchableOpacity,
  StyleSheet,
  NativeModules,
  PermissionsAndroid,
  Platform,
  Alert,
} from "react-native";

import AsyncStorage from "@react-native-async-storage/async-storage";

const { LocationModule } = NativeModules;

export default function DashboardScreen() {

  // ✅ ALL HOOKS AT TOP (NO CONDITIONS)
  const [supervisorCode, setSupervisorCode] = useState("");
  const [salesRouteCode, setSalesRouteCode] = useState("");
  const [isTracking, setIsTracking] = useState(false);
  const [statusText, setStatusText] = useState("Trip not started");

  // ✅ EFFECT (SAFE)
  useEffect(() => {
    let mounted = true;

    const loadData = async () => {
      const sup = await AsyncStorage.getItem("SUPERVISOR_CODE");
      const route = await AsyncStorage.getItem("SALES_ROUTE_CODE");

      if (mounted) {
        setSupervisorCode(sup || "");
        setSalesRouteCode(route || "");
      }
    };

    loadData();
    return () => {
      mounted = false;
    };
  }, []);

  const requestPermission = async () => {
    if (Platform.OS === "android") {
      await PermissionsAndroid.request(
        PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION
      );
      await PermissionsAndroid.request(
        PermissionsAndroid.PERMISSIONS.ACCESS_BACKGROUND_LOCATION
      );
    }
  };

  // ▶ START
  const start = async () => {
    if (isTracking) {
      Alert.alert("Already Started", "Trip is already running");
      return;
    }

    if (!supervisorCode || !salesRouteCode) {
      Alert.alert("Error", "Missing Supervisor or Route code");
      return;
    }

    await requestPermission();

    LocationModule.startTracking(
      Number(supervisorCode),
      Number(salesRouteCode)
    );

    setIsTracking(true);
    setStatusText("Trip started");
  };

  // ⏹ STOP
  const stop = () => {
    if (!isTracking) {
      Alert.alert("Not Started", "Trip is not running");
      return;
    }

    LocationModule.stopTracking();

    setIsTracking(false);
    setStatusText("Trip stopped");
  };

  return (
    <View style={styles.container}>
      <Text style={styles.title}>Tracking</Text>

      <Text style={styles.info}>Supervisor: {supervisorCode}</Text>
      <Text style={styles.info}>Route: {salesRouteCode}</Text>

      <Text
        style={[
          styles.status,
          { color: isTracking ? "green" : "red" },
        ]}
      >
        {statusText}
      </Text>

      <TouchableOpacity
        style={[styles.startBtn, { opacity: isTracking ? 0.5 : 1 }]}
        onPress={start}
        disabled={isTracking}
      >
        <Text style={styles.text}>START</Text>
      </TouchableOpacity>

      <TouchableOpacity
        style={[styles.stopBtn, { opacity: !isTracking ? 0.5 : 1 }]}
        onPress={stop}
        disabled={!isTracking}
      >
        <Text style={styles.text}>STOP</Text>
      </TouchableOpacity>
    </View>
  );
}

const styles = StyleSheet.create({
  container: { flex: 1, justifyContent: "center", alignItems: "center" },
  title: { fontSize: 24, marginBottom: 20 },
  info: { fontSize: 16, marginBottom: 4 },
  status: {
    marginTop: 10,
    marginBottom: 20,
    fontSize: 16,
    fontWeight: "bold",
  },
  startBtn: {
    backgroundColor: "green",
    padding: 16,
    marginTop: 20,
    width: 160,
    alignItems: "center",
  },
  stopBtn: {
    backgroundColor: "red",
    padding: 16,
    marginTop: 10,
    width: 160,
    alignItems: "center",
  },
  text: { color: "#fff", fontWeight: "bold" },
});
