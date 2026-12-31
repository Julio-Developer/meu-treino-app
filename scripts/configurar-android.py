#!/usr/bin/env python3
"""Ajusta o projeto Android gerado pelo Capacitor: versão, permissões, Health Connect e assinatura.
Uso: python3 scripts/configurar-android.py <numero_da_versao>"""
import re, sys, pathlib
N = sys.argv[1] if len(sys.argv) > 1 else "1"
root = pathlib.Path("android")
# versão
g = root / "app/build.gradle"; s = g.read_text()
s = re.sub(r"versionCode \d+", f"versionCode {N}", s, count=1)
s = re.sub(r'versionName "[^"]*"', f'versionName "1.0.{N}"', s, count=1)
if "signingConfigs" not in s:
    s += """
android {
    signingConfigs {
        fixa {
            storeFile file('meutreino.keystore')
            storePassword System.getenv('SENHA_CHAVE')
            keyAlias 'meutreino'
            keyPassword System.getenv('SENHA_CHAVE')
        }
    }
    buildTypes {
        debug { signingConfig signingConfigs.fixa }
    }
}
"""
g.write_text(s)
# minSdk 26 (exigido pelo Health Connect)
v = root / "variables.gradle"; vs = v.read_text()
vs = re.sub(r"minSdkVersion = \d+", "minSdkVersion = 26", vs)
vs = re.sub(r"compileSdkVersion = \d+", "compileSdkVersion = 36", vs); v.write_text(vs)
# Health Connect 1.1 exige Android Gradle Plugin 8.9.1+
b = root / "build.gradle"; bs = b.read_text()
bs = re.sub(r"com\.android\.tools\.build:gradle:[\d.]+", "com.android.tools.build:gradle:8.9.1", bs); b.write_text(bs)
gp = root / "gradle.properties"; gps = gp.read_text()
if "suppressUnsupportedCompileSdk" not in gps: gp.write_text(gps + "\nandroid.suppressUnsupportedCompileSdk=36\n")
# manifesto
m = root / "app/src/main/AndroidManifest.xml"; ms = m.read_text()
perms = ["android.permission.VIBRATE", "android.permission.WAKE_LOCK", "android.permission.POST_NOTIFICATIONS",
         "android.permission.USE_EXACT_ALARM",
         "android.permission.health.READ_EXERCISE", "android.permission.health.READ_HEART_RATE",
         "android.permission.health.READ_TOTAL_CALORIES_BURNED", "android.permission.health.READ_ACTIVE_CALORIES_BURNED",
         "android.permission.health.READ_WEIGHT", "android.permission.health.READ_BODY_FAT",
         "android.permission.health.READ_BASAL_METABOLIC_RATE", "android.permission.health.READ_HEALTH_DATA_HISTORY"]
add = "".join(f'\n    <uses-permission android:name="{p}" />' for p in perms if p not in ms)
if "WRITE_EXTERNAL_STORAGE" not in ms:
    add += '\n    <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="29" />\n    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />'
ms = ms.replace('<uses-permission android:name="android.permission.INTERNET" />', '<uses-permission android:name="android.permission.INTERNET" />' + add, 1)
if "<queries>" not in ms:
    ms = ms.replace("<application", '<queries>\n        <package android:name="com.google.android.apps.healthdata" />\n    </queries>\n\n    <application', 1)
if "ACTION_SHOW_PERMISSIONS_RATIONALE" not in ms:
    # Health Connect exige uma tela de "por que pedimos permissão" (Android 13-) e um alias (Android 14+)
    ms = re.sub(r'(<activity[^>]*android:name="\.MainActivity"[^>]*>)',
                r'\1\n            <intent-filter>\n                <action android:name="androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" />\n            </intent-filter>', ms, count=1, flags=re.S)
    ms = ms.replace("</application>", """        <activity-alias
            android:name="ViewPermissionUsageActivity"
            android:exported="true"
            android:targetActivity=".MainActivity"
            android:permission="android.permission.START_VIEW_PERMISSION_USAGE">
            <intent-filter>
                <action android:name="android.intent.action.VIEW_PERMISSION_USAGE" />
                <category android:name="android.intent.category.HEALTH_PERMISSIONS" />
            </intent-filter>
        </activity-alias>
    </application>""", 1)
m.write_text(ms)

# ---- código nativo: Now Bar (Live Updates) e widgets
import shutil
nat = pathlib.Path(__file__).resolve().parent.parent / "native"
pkg = root / "app/src/main/java/com/juliogabriel/meutreino"
for f in (nat / "java").glob("*.java"):
    shutil.copy(f, pkg / f.name)
res = root / "app/src/main/res"
for d in (nat / "res").iterdir():
    (res / d.name).mkdir(parents=True, exist_ok=True)
    for f in d.iterdir():
        shutil.copy(f, res / d.name / f.name)
ma = pkg / "MainActivity.java"
ma.write_text("""package com.juliogabriel.meutreino;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(LivePlugin.class);
        super.onCreate(savedInstanceState);
    }
}
""")
ms = m.read_text()
if "POST_PROMOTED_NOTIFICATIONS" not in ms:
    ms = ms.replace('<uses-permission android:name="android.permission.INTERNET" />', '<uses-permission android:name="android.permission.INTERNET" />\n    <uses-permission android:name="android.permission.POST_PROMOTED_NOTIFICATIONS" />', 1)
if 'android:scheme="meutreino"' not in ms:
    ms = re.sub(r'(<activity[^>]*android:name="\.MainActivity"[^>]*>)',
                r'\1\n            <intent-filter>\n                <action android:name="android.intent.action.VIEW" />\n                <category android:name="android.intent.category.DEFAULT" />\n                <category android:name="android.intent.category.BROWSABLE" />\n                <data android:scheme="meutreino" />\n            </intent-filter>', ms, count=1, flags=re.S)
if "WidgetHoje" not in ms:
    rx = ""
    for name, info, label in [("WidgetHoje","widget_hoje_info","Treino de hoje"),("WidgetSemana","widget_semana_info","Semana e sequência"),("WidgetNivel","widget_nivel_info","Nível e XP")]:
        rx += f"""        <receiver android:name=".{name}" android:exported="false" android:label="{label}">
            <intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE" /></intent-filter>
            <meta-data android:name="android.appwidget.provider" android:resource="@xml/{info}" />
        </receiver>
"""
    rx += '        <receiver android:name=".LiveReceiver" android:exported="false" />\n'
    ms = ms.replace("</application>", rx + "    </application>", 1)
if "com.samsung.android.support.ongoing_activity" not in ms:
    ms = ms.replace("</application>", '        <meta-data android:name="com.samsung.android.support.ongoing_activity" android:value="true" />\n    </application>', 1)
m.write_text(ms)
print("Android configurado: versão 1.0." + N)
