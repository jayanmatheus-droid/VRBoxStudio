#!/usr/bin/env python3
"""Baixa o modelo oficial MediaPipe Hand Landmarker e gera o APK debug."""
from pathlib import Path
import os, shutil, subprocess, sys, urllib.request

ROOT = Path(__file__).resolve().parent
MODEL = ROOT / "app/src/main/assets/hand_landmarker.task"
MODEL_URL = "https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task"

def main():
    gradle = shutil.which("gradle")
    if not gradle:
        print("ERRO: Gradle 8.7+ não encontrado.")
        return 2
    if not (os.environ.get("ANDROID_SDK_ROOT") or os.environ.get("ANDROID_HOME")):
        print("ERRO: defina ANDROID_SDK_ROOT (ou ANDROID_HOME).")
        return 2
    if not MODEL.exists() or MODEL.stat().st_size < 1_000_000:
        MODEL.parent.mkdir(parents=True, exist_ok=True)
        print("Baixando modelo oficial MediaPipe Hand Landmarker…")
        try:
            urllib.request.urlretrieve(MODEL_URL, MODEL)
        except Exception as exc:
            print("Falha ao baixar o modelo:", exc)
            return 3
    print("Gerando APK…", flush=True)
    result = subprocess.run([gradle, "--no-daemon", "assembleDebug"], cwd=ROOT)
    if result.returncode:
        print("Build falhou. Confira JDK 17+, Android SDK Platform 35 e internet para dependências.")
        return result.returncode
    apk = ROOT / "app/build/outputs/apk/debug/app-debug.apk"
    if not apk.exists():
        print("APK não encontrado após o build.")
        return 4
    print("APK criado:", apk)
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
