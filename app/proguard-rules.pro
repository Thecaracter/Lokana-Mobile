# Lokana Mobile R8 rules.
# JS bridge methods are called from WebView JavaScript by name.
-keepclassmembers class id.lokana.mobile.webview.LokanaJsBridge {
    public *;
}
# Keep source file/line info for readable crash reports.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
