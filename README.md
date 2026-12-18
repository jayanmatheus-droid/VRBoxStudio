# VR Box Studio 0.2.0

Projeto Android Kotlin para VR Box/Cardboard com:
- Menu inicial e logo já incorporada no cabeçalho e ícone do app.
- Hand tracking real com MediaPipe Hand Landmarker, câmera frontal e desenho dos 21 pontos por mão.
- CameraX com análise contínua de frames.
- Página de controle Bluetooth, biblioteca e visualização demonstrativa lado a lado.

## Gerar APK
Requisitos: JDK 17+, Gradle 8.7+, Android SDK Platform 35 / Build Tools 35 e conexão com internet na primeira compilação.

No terminal, dentro da pasta extraída:
```bash
python3 build_apk.py
```
O script baixa o modelo oficial `hand_landmarker.task` para `app/src/main/assets/` e chama `gradle assembleDebug`.
Saída: `app/build/outputs/apk/debug/app-debug.apk`.

## Limitações importantes
- O tracking usa MediaPipe e requer câmera livre, iluminação adequada e mãos visíveis.
- O encaixe VR Box tradicional pode obstruir a câmera frontal do telefone. O tracking não pode funcionar se a lente não enxergar as mãos.
- O app desenha landmarks em preview de câmera; não é ainda um sistema de controle universal para jogos.
- A tela VR é uma demonstração lado a lado, não renderização 3D completa com distorção óptica.
