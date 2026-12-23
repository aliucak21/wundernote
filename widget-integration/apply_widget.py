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
for java_file in sorted(integration.glob("*.java")):
    shutil.copy(java_file, java_dir)
for sub in ("layout", "drawable", "xml"):
    src = integration / "res" / sub
    dst = res_dir / sub
    dst.mkdir(parents=True, exist_ok=True)
    for f in src.iterdir():
        shutil.copy(f, dst / f.name)

# --- AndroidManifest.xml: izinler + receiver'lar ekle ---
manifest = android_app / "AndroidManifest.xml"
text = manifest.read_text(encoding="utf-8")
if "android.permission.SCHEDULE_EXACT_ALARM" not in text:
    permissions = (
        '    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />\n'
        '    <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />\n'
        '    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />\n'
    )
    if "<application" in text:
        text = text.replace("<application", permissions + "<application", 1)
        manifest.write_text(text, encoding="utf-8")
if "WunderNoteWidgetProvider" not in text:
    text = manifest.read_text(encoding="utf-8")
    receiver = """        <receiver android:name=".WunderNoteWidgetProvider" android:exported="true" android:label="Bugun Gorevleri">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
                <action android:name="com.aliucak21.wundernote.TOGGLE_TASK" />
            </intent-filter>
            <meta-data android:name="android.appwidget.provider" android:resource="@xml/wundernote_widget_info" />
        </receiver>
        <receiver android:name=".WunderNoteAlarmReceiver" android:exported="false" />
        <receiver android:name=".WunderNoteBootReceiver" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
            </intent-filter>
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
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 123);
            }
        } catch (Exception ignored) {
        }
        try {
            final Context widgetContext = getApplicationContext();
            if (getBridge() != null && getBridge().getWebView() != null) {
                getBridge().getWebView().addJavascriptInterface(new Object() {
                    @JavascriptInterface
                    public void syncToday(String json) {
                        WunderNoteWidgetProvider.saveAndUpdate(widgetContext, json);
                    }
                    @JavascriptInterface
                    public void syncAlarms(String json) {
                        WunderNoteAlarmScheduler.scheduleAll(widgetContext, json);
                    }
                    @JavascriptInterface
                    public void syncBackup(String json) {
                        WunderNoteBackup.write(widgetContext, json);
                    }
                    @JavascriptInterface
                    public String getToday() {
                        return widgetContext.getSharedPreferences(
                                WunderNoteWidgetProvider.PREFS, Context.MODE_PRIVATE)
                                .getString(WunderNoteWidgetProvider.KEY, "[]");
                    }
                }, "AndroidWidget");
            }
        } catch (Exception ignored) {
        }
"""

kotlin_bridge = """
        try {
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 123)
            }
        } catch (ignored: Exception) {
        }
        try {
            val widgetContext = applicationContext
            val webView = bridge?.webView
            webView?.addJavascriptInterface(object : Any() {
                @JavascriptInterface
                fun syncToday(json: String) {
                    WunderNoteWidgetProvider.saveAndUpdate(widgetContext, json)
                }
                @JavascriptInterface
                fun syncAlarms(json: String) {
                    WunderNoteAlarmScheduler.scheduleAll(widgetContext, json)
                }
                @JavascriptInterface
                fun syncBackup(json: String) {
                    WunderNoteBackup.write(widgetContext, json)
                }
                @JavascriptInterface
                fun getToday(): String {
                    return widgetContext.getSharedPreferences(
                        WunderNoteWidgetProvider.PREFS, Context.MODE_PRIVATE)
                        .getString(WunderNoteWidgetProvider.KEY, "[]") ?: "[]"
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

# --- Uygulama ikonu (saf Python PNG uretici: mavi gradyan + beyaz tik) ---
import struct
import zlib

def _png_bytes(size, color_at):
    raw = bytearray()
    for y in range(size):
        raw.append(0)
        for x in range(size):
            raw.extend(color_at(x / max(size - 1, 1), y / max(size - 1, 1)))
    def chunk(tag, data):
        out = struct.pack(">I", len(data)) + tag + data
        return out + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 2, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    png += chunk(b"IEND", b"")
    return png

def _dist_to_segment(px, py, x1, y1, x2, y2):
    dx, dy = x2 - x1, y2 - y1
    if dx == 0 and dy == 0:
        return ((px - x1) ** 2 + (py - y1) ** 2) ** 0.5
    t = max(0.0, min(1.0, ((px - x1) * dx + (py - y1) * dy) / (dx * dx + dy * dy)))
    cx, cy = x1 + t * dx, y1 + t * dy
    return ((px - cx) ** 2 + (py - cy) ** 2) ** 0.5

def _icon_color(nx, ny):
    t = (nx + ny) / 2.0
    r = int(30 + (37 - 30) * t)
    g = int(58 + (99 - 58) * t)
    b = int(95 + (235 - 95) * t)
    d = min(
        _dist_to_segment(nx, ny, 0.20, 0.52, 0.42, 0.74),
        _dist_to_segment(nx, ny, 0.42, 0.74, 0.82, 0.26),
    )
    if d < 0.065:
        return (255, 255, 255)
    return (r, g, b)

for folder, size in (("mipmap-mdpi", 48), ("mipmap-hdpi", 72), ("mipmap-xhdpi", 96),
                     ("mipmap-xxhdpi", 144), ("mipmap-xxxhdpi", 192)):
    target = res_dir / folder
    target.mkdir(parents=True, exist_ok=True)
    data = _png_bytes(size, _icon_color)
    (target / "ic_launcher.png").write_bytes(data)
    (target / "ic_launcher_round.png").write_bytes(data)

splash_dir = res_dir / "drawable"
splash_dir.mkdir(parents=True, exist_ok=True)
(splash_dir / "splash.png").write_bytes(_png_bytes(512, _icon_color))

# --- Release imzalama (keystore GitHub cache'inden gelir, bkz. workflow) ---
gradle_file = root / "android" / "app" / "build.gradle"
if gradle_file.exists():
    g = gradle_file.read_text(encoding="utf-8")
    if "wundernote-release.keystore" not in g:
        signing = (
            "    signingConfigs {\n"
            "        release {\n"
            "            storeFile file(\"${System.getenv('HOME')}/.android/wundernote-release.keystore\")\n"
            "            storePassword 'wundernote2026'\n"
            "            keyAlias 'wundernote'\n"
            "            keyPassword 'wundernote2026'\n"
            "        }\n"
            "    }\n"
        )
        if "    buildTypes {" in g:
            g = g.replace("    buildTypes {", signing + "    buildTypes {", 1)
        cut = g.find("    buildTypes {")
        if cut >= 0:
            head, tail = g[:cut], g[cut:]
            tail = tail.replace("        release {",
                                "        release {\n            signingConfig signingConfigs.release\n", 1)
            g = head + tail
        gradle_file.write_text(g, encoding="utf-8")

print("WunderNote widget basariyla eklendi")
