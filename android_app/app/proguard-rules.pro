# Add ProGuard rules for CallGuard AI Production Release
# Keep data classes and JSON serialization models
-keep class com.callguardai.client.AlertEvent { *; }
-keep class com.callguardai.client.LocalRiskAssessment { *; }

# Keep service and receiver entry points
-keep public class com.callguardai.client.* extends android.app.Service { *; }
-keep public class com.callguardai.client.* extends android.content.BroadcastReceiver { *; }
-keep public class com.callguardai.client.* extends android.service.notification.NotificationListenerService { *; }
-keep public class com.callguardai.client.* extends android.service.quicksettings.TileService { *; }

# Keep JSON serialization (org.json)
-keep class org.json.** { *; }
