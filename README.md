# Mur de Messages — application Android

Application mobile séparée du site web. Elle conserve le mur et les règles existantes en utilisant l’URL publique officielle dans une coque Android native : pseudo anonyme, publication, réactions, temps réel, murs personnels et partage restent gérés par le serveur.

## Ouvrir dans Android Studio

1. Ouvre le dossier `mur-de-message-mobile` dans Android Studio.
2. Attends la synchronisation Gradle.
3. Lance l’émulateur ou branche un téléphone Android 8.0 (API 26) ou plus récent.
4. Exécute la configuration `app`.

Le projet utilise le SDK Android 37 installé avec Android Studio. Il ne contient aucune clé secrète : l’application ne connaît que l’URL publique `https://mur-message.vercel.app/`.

## Version 1

- Affichage mobile du mur existant dans une WebView sécurisée HTTPS.
- Stockage local du pseudo et des préférences via le stockage du site.
- Navigation arrière Android, liens externes ouverts dans le navigateur et partage natif.
- Liens profonds HTTPS vers le mur et les murs personnels.

Une prochaine version peut ajouter des notifications push et une interface 100 % native, mais cela nécessite une configuration Firebase et un compte Google Play séparés.
