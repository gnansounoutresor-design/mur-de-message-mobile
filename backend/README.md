# Backend mobile indépendant

Le dossier `backend/` décrit une nouvelle base Supabase réservée à l'application mobile. Elle ne réutilise aucune table de `mur-message.vercel.app`.

## Mise en place

1. Créer un nouveau projet Supabase, par exemple `mur-messages-mobile`.
2. Ouvrir **SQL Editor** et exécuter `supabase/migrations/001_mobile_app.sql`.
3. Exécuter ensuite `supabase/migrations/002_mobile_photos.sql` pour créer le bucket Storage `mobile-photos` et ses règles d'upload/lecture. En production, il est recommandé de remplacer l'upload public par une Edge Function qui émet des URLs signées.
4. Renseigner l'URL Supabase et la clé publishable dans la configuration native de l'application. Ne jamais embarquer la clé secrète/service-role dans Android ou iOS.

## Notifications

Les deux clients demandent déjà l'autorisation et affichent une notification locale après une publication. Les notifications à distance (application fermée ou nouvel appareil) nécessitent encore :

- Firebase Cloud Messaging et `google-services.json` pour Android ;
- une clé APNs et une capacité Push Notifications dans Xcode pour iOS ;
- une fonction serveur qui lit `mobile_devices` et envoie les notifications.

Cette séparation évite que l'application mobile dépende du site web existant et permet de faire évoluer son design, ses thèmes et ses règles indépendamment.
