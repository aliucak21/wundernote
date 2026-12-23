#!/usr/bin/env python3
"""Generated Android projesine WunderNote 'Bugun' widget'ini yamalar."""
import pathlib
import shutil
import sys

root = pathlib.Path.cwd()
integration = root / "widget-integration"
android_app = root / "android" / "app" / "src" / "main"
java_dir = android_app / "java" / "com" / "aliucak21" / "wundernote"
res_dir = android_app / "res"

if not android_app.exists():
    sys.exit(f"Android projesi bulunamadi: {android_app}")

java_dir.mkdir(parents=True, exist_ok=True)
shutil.copy(integration / "WunderNoteWidgetProvider.java", java_dir)
for sub in ("layout", "drawable", "xml"):
    src = integration / "res" / sub
    dst = res_dir / sub
    dst.mkdir(parents=True, exist_ok=True)
    for f in src.iterdir():
        shutil.copy(f, dst / f.name)

# --- AndroidManifest.xml: receiver ekle ---
manifest = android_app / "AndroidManifest.xml"
text = manifest.read_text(encoding="utf-8")
if "WunderNoteWidgetProvider" not in text:
    receiver = """        <receiver android:name=".WunderNoteWidgetProvider" android:exported="true" android:label="Bugun Gorevleri">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data android:name="android.appwidget.provider" android:resource="@xml/wundernote_widget_info" />
        </receiver>
"""
    if "</application>" not in text:
        sys.exit("AndroidManifest.xml icinde </application> yok")
    text = text.replace("</application>", receiver + "    </application>", 1)
    manifest.write_text(text, encoding="utf-8")

# --- MainActivity.java: JS -> widget koprusu ekle ---
activity = java_dir / "MainActivity.java"
text = activity.read_text(encoding="utf-8")
if "AndroidWidget" not in text:
    imports = (
        "import android.content.Context;\n"
        "import android.webkit.JavascriptInterface;\n"
    )
    if "import android.webkit.JavascriptInterface;" not in text:
        text = text.replace("import com.getcapacitor.BridgeActivity;",
                            "import com.getcapacitor.BridgeActivity;\n" + imports, 1)
    bridge_code = """
        try {
            final Context widgetContext = getApplicationContext();
            if (getBridge() != null && getBridge().getWebView() != null) {
                getBridge().getWebView().addJavascriptInterface(new Object() {
                    @JavascriptInterface
                    public void syncToday(String json) {
                        WunderNoteWidgetProvider.saveAndUpdate(widgetContext, json);
                    }
                }, "AndroidWidget");
            }
        } catch (Exception ignored) {
        }
"""
    anchor = "super.onCreate(savedInstanceState);"
    if anchor not in text:
        sys.exit("MainActivity.java icinde super.onCreate bulunamadi")
    text = text.replace(anchor, anchor + bridge_code, 1)
    activity.write_text(text, encoding="utf-8")

print("WunderNote widget basariyla eklendi")
