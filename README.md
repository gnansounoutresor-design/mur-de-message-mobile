# Mur de Messages — application mobile autonome

Cette version est une vraie application mobile séparée du site web. Elle possède son propre stockage local, son propre design et un schéma de base cloud indépendant dans `backend/`.

## Fonctionnalités natives

- écran rapide sans WebView ni dépendance au site web ;
- pseudo aléatoire à chaque publication ;
- classement par nombre de réactions ;
- réactions multiples avec le bouton `+` ;
- ajout de photos depuis la galerie ;
- thèmes automatiques par période (Noël, Pâques, printemps, été, automne, Octobre rose, Novembre bleu) avec décorations ;
- sélection manuelle d'un thème ;
- notifications locales après publication ;
- entrée « Mes murs invités » avec conservation des liens après fermeture de l’application ;
- ouverture d’un lien reçu depuis le site via le schéma `murmessages://save?url=...` ;
- base locale SQLite sur Android et SwiftData sur iOS.

## Android

Ouvre le dossier dans Android Studio puis lance `app`. Le projet se compile avec Android 8.0 (API 26) ou plus récent. Pour installer l'APK debug :

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## iOS

Ouvre `ios/MurMessages.xcodeproj` sur macOS avec Xcode 15 ou supérieur. La cible utilise SwiftUI et SwiftData et demande iOS 17 ou plus récent. Le workflow GitHub Actions `iOS build` vérifie la compilation sur macOS.

## Base cloud indépendante

Le schéma Supabase séparé se trouve dans `backend/supabase/migrations/001_mobile_app.sql`. Il contient les murs, messages, photos, réactions et appareils de notification. Il faut créer un nouveau projet Supabase pour l'utiliser ; aucun secret de la base ne doit être placé dans l'application.

Les notifications distantes nécessitent ensuite Firebase Cloud Messaging (Android), APNs (iOS) et une fonction serveur. Les notifications locales sont déjà fonctionnelles dans les deux clients.

## Retrouver une invitation

Depuis un mur du site, le bouton **Enregistrer dans Mes murs** mémorise le lien dans le navigateur et tente d’ouvrir l’application. Dans l’application, l’entrée **Mes murs invités** permet aussi de coller manuellement un lien, de le rouvrir ou de le retirer. Les liens sont conservés localement sur l’appareil : aucune création de compte n’est nécessaire.
