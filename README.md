# Appli de mamie

Page web (appeler, bus, courrier, photos) et widgets Android. Rien de personnel n'est stocké ici : contacts, photos et clé Mistral restent dans l'appareil.

- `index.html` : toute l'appli
- `visages/` : détection de visages MediaPipe (Google, licence Apache 2.0), exécutée dans l'appareil
- `horaires.json` : horaires CTS de la C9, mis à jour chaque nuit par `maj_horaires.py`
- `widgets-mamie.apk` : widgets à installer sur le téléphone et la tablette (source dans `android/`)

Ne jamais mettre ici la clé Mistral ni la clé de signature Android.
