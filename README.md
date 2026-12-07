# Mur de Messages — applications Android et iOS

Applications mobiles séparées du site web. Elles conservent le mur et les règles existantes en utilisant l’URL publique officielle : pseudo anonyme, publication, réactions, temps réel, murs personnels et partage restent gérés par le serveur.

## Ouvrir dans Android Studio

1. Ouvre le dossier `mur-de-message-mobile` dans Android Studio.
2. Attends la synchronisation Gradle.
3. Lance l’émulateur ou branche un téléphone Android 8.0 (API 26) ou plus récent.
4. Exécute la configuration `app`.

Le projet utilise le SDK Android 37 installé avec Android Studio. Il ne contient aucune clé secrète : l’application ne connaît que l’URL publique `https://mur-message.vercel.app/`.

## iOS

Le dossier `ios/` contient le projet Xcode SwiftUI avec la même expérience connectée au backend : `WKWebView` sécurisé, liens profonds HTTPS, partage natif et rechargement. Ouvre `ios/MurMessages.xcodeproj` sur macOS avec Xcode 15 ou supérieur, puis lance la cible `MurMessages` sur un simulateur ou un iPhone. Le workflow GitHub Actions `iOS build` vérifie automatiquement la compilation sur macOS.

La signature, l’archive IPA et la publication App Store nécessitent un Mac, un compte Apple Developer et les certificats Apple. Aucun secret Turso, Supabase ou Vercel ne doit être ajouté dans l’application.

## Version 1

- Affichage mobile du mur existant dans une WebView sécurisée HTTPS.
- Stockage local du pseudo et des préférences via le stockage du site.
- Navigation arrière Android, liens externes ouverts dans le navigateur et partage natif.
- Liens profonds HTTPS vers le mur et les murs personnels.
- Même backend et mêmes données sur Android et iOS ; l’application ne duplique pas la base et ne peut pas contourner l’administration.

Une prochaine version peut ajouter des notifications push et des écrans 100 % natifs, mais cela nécessite Firebase/APNs, des comptes de publication et une gestion de certificats séparés.
