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

# --- MainActivity: JS -> widget koprusu ekle (Java veya Kotlin sablonu) ---
java_activity = java_dir / "MainActivity.java"
kotlin_activity = java_dir / "MainActivity.kt"

java_bridge = """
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

kotlin_bridge = """
        try {
            val widgetContext = applicationContext
            val webView = bridge?.webView
            webView?.addJavascriptInterface(object : Any() {
                @JavascriptInterface
                fun syncToday(json: String) {
                    WunderNoteWidgetProvider.saveAndUpdate(widgetContext, json)
                }
            }, "AndroidWidget")
        } catch (ignored: Exception) {
        }
"""

def add_imports(text, imports):
    if "import android.webkit.JavascriptInterface" in text:
        return text
    anchor = "import com.getcapacitor.BridgeActivity"
    if anchor in text:
        lines = text.splitlines(True)
        for i, line in enumerate(lines):
            if line.startswith(anchor):
                lines.insert(i + 1, imports)
                return "".join(lines)
    return imports + text

def insert_before_last_brace(text, code):
    stripped = text.rstrip()
    idx = stripped.rfind("}")
    if idx < 0:
        sys.exit("MainActivity icinde sinif govdesi bulunamadi")
    return stripped[:idx] + code + "\n}\n"

if kotlin_activity.exists() and not java_activity.exists():
    text = kotlin_activity.read_text(encoding="utf-8")
    print("Kotlin MainActivity sablonu kullaniliyor")
    if "AndroidWidget" not in text:
        text = add_imports(text, "import android.content.Context\nimport android.webkit.JavascriptInterface\n")
        anchor = "super.onCreate(savedInstanceState)"
        if anchor in text:
            text = text.replace(anchor, anchor + kotlin_bridge, 1)
        else:
            method = """
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
""" + kotlin_bridge + """
    }
"""
            text = insert_before_last_brace(text, method)
        kotlin_activity.write_text(text, encoding="utf-8")
else:
    text = java_activity.read_text(encoding="utf-8")
    print("Java MainActivity sablonu kullaniliyor")
    if "AndroidWidget" not in text:
        text = add_imports(text, "import android.content.Context;\nimport android.webkit.JavascriptInterface;\n")
        anchor = "super.onCreate(savedInstanceState);"
        if anchor in text:
            text = text.replace(anchor, anchor + java_bridge, 1)
        else:
            # Yeni sablon onCreate'i override etmiyor: metodu sinifin sonuna ekle
            method = """
    @Override
    protected void onCreate(android.os.Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
""" + java_bridge + """
    }
"""
            text = insert_before_last_brace(text, method)
        java_activity.write_text(text, encoding="utf-8")
    print("--- MainActivity (yamalanmis) ---")
    print(java_activity.read_text(encoding="utf-8"))

print("WunderNote widget basariyla eklendi")
