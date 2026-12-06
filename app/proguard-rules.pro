# Keep the methods the web interface calls through window.Android
-keepattributes JavascriptInterface
-keepclassmembers class com.dondelodeje.app.MainActivity$WebBridge {
    @android.webkit.JavascriptInterface <methods>;
}
