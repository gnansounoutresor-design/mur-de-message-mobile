# Mur de Messages — application mobile autonome

Cette version est une vraie application mobile séparée du site web. Elle possède son propre stockage local, son propre design et un schéma de base cloud indépendant dans `backend/`.

## Fonctionnalités natives

- écran rapide sans WebView ni dépendance au site web ;
- pseudo aléatoire à chaque publication ;
- classement par nombre de réactions ;
- réactions multiples avec le bouton `+` ;
- ajout de photos depuis la galerie ;
- anonymisation des photos à la sélection : réencodage/redimensionnement en JPEG sans métadonnées EXIF/GPS, stockage local Android dans le dossier privé de l’app ;
- thèmes automatiques par période (Noël, Pâques, printemps, été, automne, Octobre rose, Novembre bleu) avec décorations ;
- sélection manuelle d'un thème ;
- notifications locales après publication ;
- entrée « Mes murs invités » avec conservation des liens après fermeture de l’application ;
- ouverture d’un lien reçu depuis le site via le schéma `murmessages://save?url=...` ;
- base locale SQLite sur Android et SwiftData sur iOS.

## Android

Ouvre le dossier dans Android Studio puis lance `app`. Le projet se compile avec Android 8.0 (API 26) ou plus récent. Le projet contient aussi `admin-app`, une application Android distincte qui ouvre le panneau privé du site après saisie du lien d’administration ; l’accès reste protégé par le serveur et le code admin. Distribue son APK uniquement à l’admin. Compilation : `gradlew.bat :admin-app:assembleRelease`.

L’application Android publique et l’application admin activent le verrouillage système des captures et enregistrements d’écran (`FLAG_SECURE`) et désactivent les sauvegardes Android. Pour installer l’APK public debug :

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## iOS

Ouvre `ios/MurMessages.xcodeproj` sur macOS avec Xcode 15 ou supérieur. La cible utilise SwiftUI et SwiftData et demande iOS 17 ou plus récent. Le workflow GitHub Actions `iOS build` vérifie la compilation sur macOS.

## Base cloud indépendante

Le schéma Supabase séparé se trouve dans `backend/supabase/migrations/001_mobile_app.sql`. Il contient les murs, messages, photos, réactions et appareils de notification. Il faut créer un nouveau projet Supabase pour l'utiliser ; aucun secret de la base ne doit être placé dans l'application.

Les notifications distantes nécessitent ensuite Firebase Cloud Messaging (Android), APNs (iOS) et une fonction serveur. Les notifications locales sont déjà fonctionnelles dans les deux clients.

La version iOS signale son interface comme sensible pour les aperçus système et masque le contenu pendant les captures vidéo. iOS ne fournit pas de moyen fiable à une application pour bloquer une capture d’écran manuelle. Le site bloque le menu contextuel et le glisser-déposer directs sur les photos, mais tout navigateur permet toujours de photographier l’écran ou de récupérer une image déjà reçue par le navigateur ; cette protection décourage seulement le téléchargement ordinaire.

## Retrouver une invitation

Depuis un mur du site, le bouton **Enregistrer dans Mes murs** mémorise le lien dans le navigateur et tente d’ouvrir l’application. Dans l’application, l’entrée **Mes murs invités** permet aussi de coller manuellement un lien, de le rouvrir ou de le retirer. Les liens sont conservés localement sur l’appareil : aucune création de compte n’est nécessaire.
