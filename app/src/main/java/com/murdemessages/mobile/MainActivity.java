package com.murdemessages.mobile;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.media.ExifInterface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Map;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
    private static final int PICK_IMAGE = 2001;
    private MobileDbHelper database;
    private LinearLayout messagesContainer;
    private EditText composer;
    private ImageView selectedPreview;
    private Uri selectedPhoto;
    private SeasonTheme theme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        database = new MobileDbHelper(this);
        NotificationHelper.createChannel(this);
        saveIncomingWall(getIntent());
        theme = SeasonTheme.load(this);
        buildUi();
        askForNotifications();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (saveIncomingWall(intent)) showToast("Mur invité ajouté dans Mes murs");
    }

    private void buildUi() {
        getWindow().setStatusBarColor(theme.background);
        getWindow().getDecorView().setSystemUiVisibility(theme.text == Color.WHITE ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(theme.background);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(20), dp(18), dp(32));
        scroll.addView(page);

        TextView decoration = label(theme.decoration, 22, theme.accent, Typeface.NORMAL);
        page.addView(decoration, fullWidth(0));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label("Mur de Messages", 30, theme.text, Typeface.BOLD);
        titleRow.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        Button themeButton = button("Thème", theme.accent, theme.text == Color.WHITE ? Color.WHITE : theme.text);
        themeButton.setOnClickListener(view -> {
            String next = SeasonTheme.nextKey(this);
            getSharedPreferences("mur_mobile_preferences", MODE_PRIVATE).edit().putString("theme", next).apply();
            theme = SeasonTheme.load(this);
            buildUi();
        });
        titleRow.addView(themeButton);
        page.addView(titleRow, fullWidth(dp(12)));

        TextView subtitle = label(theme.title + "  •  une identité différente à chaque message", 14, soften(theme.text), Typeface.NORMAL);
        subtitle.setLineSpacing(0, 1.15f);
        page.addView(subtitle, fullWidth(dp(18)));

        Button savedWallsButton = button("Mes murs invités  ›", theme.surface, theme.accent);
        savedWallsButton.setOnClickListener(view -> showWallLibrary());
        page.addView(savedWallsButton, fullWidth(dp(16)));

        LinearLayout composerCard = card(theme.surface);
        TextView composerTitle = label("Écrire anonymement", 18, theme.text, Typeface.BOLD);
        composerCard.addView(composerTitle, fullWidth(0));
        composer = new EditText(this);
        composer.setHint("Écris quelque chose de positif…");
        composer.setTextColor(theme.text);
        composer.setHintTextColor(soften(theme.text));
        composer.setGravity(Gravity.TOP | Gravity.START);
        composer.setMinLines(3);
        composer.setPadding(dp(12), dp(10), dp(12), dp(10));
        composer.setBackground(round(soften(theme.background), dp(12)));
        composerCard.addView(composer, fullWidth(dp(10)));

        LinearLayout composerActions = new LinearLayout(this);
        composerActions.setGravity(Gravity.CENTER_VERTICAL);
        Button photoButton = button("＋ Photo", theme.background, theme.accent);
        photoButton.setOnClickListener(view -> openPhotoPicker());
        composerActions.addView(photoButton, new LinearLayout.LayoutParams(0, dp(46), 1));
        Button publish = button("Publier", theme.accent, theme.text == Color.WHITE ? Color.WHITE : theme.text);
        publish.setOnClickListener(view -> publishMessage());
        LinearLayout.LayoutParams publishParams = new LinearLayout.LayoutParams(0, dp(46), 1);
        publishParams.setMargins(dp(8), 0, 0, 0);
        composerActions.addView(publish, publishParams);
        composerCard.addView(composerActions, fullWidth(dp(10)));

        selectedPreview = new ImageView(this);
        selectedPreview.setAdjustViewBounds(true);
        selectedPreview.setMaxHeight(dp(140));
        selectedPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        selectedPreview.setVisibility(selectedPhoto == null ? View.GONE : View.VISIBLE);
        if (selectedPhoto != null) selectedPreview.setImageURI(selectedPhoto);
        composerCard.addView(selectedPreview, fullWidth(dp(10)));
        page.addView(composerCard, fullWidth(dp(16)));

        TextView sorting = label("Les messages les plus appréciés apparaissent en premier", 13, soften(theme.text), Typeface.NORMAL);
        page.addView(sorting, fullWidth(dp(10)));

        messagesContainer = new LinearLayout(this);
        messagesContainer.setOrientation(LinearLayout.VERTICAL);
        page.addView(messagesContainer, fullWidth(0));
        renderMessages();

        FrameLayout root = new FrameLayout(this);
        root.addView(scroll, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }

    private boolean saveIncomingWall(Intent intent) {
        if (intent == null || intent.getData() == null) return false;
        Uri data = intent.getData();
        String wallUrl = null;
        if ("murmessages".equalsIgnoreCase(data.getScheme())) wallUrl = data.getQueryParameter("url");
        else if (SavedWallStore.isWallUrl(data.toString())) wallUrl = data.toString();
        return wallUrl != null && SavedWallStore.add(this, wallUrl, SavedWallStore.titleFor(wallUrl));
    }

    private void showWallLibrary() {
        getWindow().setStatusBarColor(theme.background);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(20), dp(18), dp(32));
        page.setBackgroundColor(theme.background);

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        Button back = button("‹", theme.surface, theme.text);
        back.setOnClickListener(view -> buildUi());
        heading.addView(back, new LinearLayout.LayoutParams(dp(48), dp(44)));
        TextView title = label("Mes murs invités", 27, theme.text, Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        titleParams.setMargins(dp(12), 0, 0, 0);
        heading.addView(title, titleParams);
        Button add = button("＋", theme.accent, theme.text == Color.WHITE ? Color.WHITE : theme.text);
        add.setContentDescription("Ajouter un lien de mur");
        add.setOnClickListener(view -> showAddWallDialog());
        heading.addView(add, new LinearLayout.LayoutParams(dp(48), dp(44)));
        page.addView(heading, fullWidth(dp(12)));

        TextView helper = label("Enregistre le lien reçu par invitation : il restera disponible ici après fermeture de l’application.", 14, soften(theme.text), Typeface.NORMAL);
        helper.setLineSpacing(0, 1.15f);
        page.addView(helper, fullWidth(dp(18)));

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        List<SavedWallStore.WallLink> walls = SavedWallStore.list(this);
        if (walls.isEmpty()) {
            LinearLayout empty = card(theme.surface);
            TextView emptyText = label("Aucun mur enregistré pour le moment. Utilise le bouton + ou le bouton d’invitation sur le site.", 16, theme.text, Typeface.NORMAL);
            emptyText.setLineSpacing(0, 1.15f);
            empty.addView(emptyText, fullWidth(dp(20)));
            list.addView(empty, fullWidth(0));
        } else {
            for (SavedWallStore.WallLink wall : walls) addSavedWallCard(list, wall);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        page.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(page);
    }

    private void addSavedWallCard(LinearLayout list, SavedWallStore.WallLink wall) {
        LinearLayout item = card(theme.surface);
        TextView title = label(wall.title, 18, theme.text, Typeface.BOLD);
        item.addView(title, fullWidth(0));
        TextView url = label(wall.url, 12, soften(theme.text), Typeface.NORMAL);
        url.setSingleLine(true);
        item.addView(url, fullWidth(dp(10)));
        LinearLayout actions = new LinearLayout(this);
        Button open = button("Ouvrir", theme.accent, theme.text == Color.WHITE ? Color.WHITE : theme.text);
        open.setOnClickListener(view -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(wall.url))); }
            catch (Exception ignored) { showToast("Impossible d’ouvrir ce lien"); }
        });
        actions.addView(open, new LinearLayout.LayoutParams(0, dp(44), 1));
        Button remove = button("Retirer", theme.background, theme.text);
        remove.setOnClickListener(view -> {
            SavedWallStore.remove(this, wall.url);
            showWallLibrary();
        });
        LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(0, dp(44), 1);
        removeParams.setMargins(dp(8), 0, 0, 0);
        actions.addView(remove, removeParams);
        item.addView(actions, fullWidth(0));
        list.addView(item, fullWidth(dp(12)));
    }

    private void showAddWallDialog() {
        EditText input = new EditText(this);
        input.setHint("https://mur-message.vercel.app/mon-mur");
        input.setSingleLine(true);
        int padding = dp(20);
        input.setPadding(padding, dp(8), padding, dp(8));
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("Ajouter un mur invité")
                .setMessage("Colle le lien reçu par la personne qui t’a invité.")
                .setView(input)
                .setNegativeButton("Annuler", null)
                .setPositiveButton("Enregistrer", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String url = input.getText().toString().trim();
            if (!SavedWallStore.add(this, url, SavedWallStore.titleFor(url))) {
                input.setError("Lien de mur invalide");
                return;
            }
            dialog.dismiss();
            showWallLibrary();
        }));
        dialog.show();
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void renderMessages() {
        if (messagesContainer == null) return;
        messagesContainer.removeAllViews();
        List<Message> messages = database.getMessages();
        if (messages.isEmpty()) {
            LinearLayout empty = card(theme.surface);
            TextView text = label("Le mur est prêt. Sois la première personne à laisser un message ✨", 16, theme.text, Typeface.NORMAL);
            text.setGravity(Gravity.CENTER);
            empty.addView(text, fullWidth(dp(26)));
            messagesContainer.addView(empty, fullWidth(0));
            return;
        }
        for (Message message : messages) addMessageCard(message);
    }

    private void addMessageCard(Message message) {
        LinearLayout card = card(theme.surface);
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView nickname = label(message.nickname, 15, theme.accent, Typeface.BOLD);
        header.addView(nickname, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        TextView time = label(android.text.format.DateUtils.getRelativeTimeSpanString(message.createdAt, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS).toString(), 12, soften(theme.text), Typeface.NORMAL);
        header.addView(time);
        card.addView(header, fullWidth(0));

        if (!message.body.isEmpty()) {
            TextView body = label(message.body, 17, theme.text, Typeface.NORMAL);
            body.setLineSpacing(0, 1.2f);
            card.addView(body, fullWidth(dp(10)));
        }
        if (message.photoUri != null && !message.photoUri.isEmpty()) {
            ImageView photo = new ImageView(this);
            photo.setAdjustViewBounds(true);
            photo.setMaxHeight(dp(280));
            photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
            photo.setImageURI(Uri.parse(message.photoUri));
            card.addView(photo, fullWidth(dp(10)));
        }

        HorizontalScrollView reactionScroll = new HorizontalScrollView(this);
        reactionScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout reactions = new LinearLayout(this);
        reactions.setGravity(Gravity.CENTER_VERTICAL);
        for (Map.Entry<String, Integer> entry : message.reactions().entrySet()) {
            Button reaction = button(entry.getKey() + " " + entry.getValue(), soften(theme.background), theme.text);
            reaction.setOnClickListener(view -> {
                database.addReaction(message.id, entry.getKey());
                renderMessages();
            });
            reactions.addView(reaction, new LinearLayout.LayoutParams(dp(70), dp(40)));
        }
        Button addReaction = button("＋", theme.accent, theme.text == Color.WHITE ? Color.WHITE : theme.text);
        addReaction.setContentDescription("Ajouter une réaction");
        addReaction.setOnClickListener(view -> showReactionMenu(view, message.id));
        reactions.addView(addReaction, new LinearLayout.LayoutParams(dp(48), dp(40)));
        reactionScroll.addView(reactions);
        card.addView(reactionScroll, fullWidth(dp(10)));
        LinearLayout.LayoutParams params = fullWidth(dp(12));
        messagesContainer.addView(card, params);
    }

    private void showReactionMenu(View anchor, long messageId) {
        PopupMenu menu = new PopupMenu(this, anchor);
        String[] emojis = {"👍", "❤️", "😂", "😮", "😢", "🎉", "🔥", "👏"};
        for (String emoji : emojis) menu.getMenu().add(emoji);
        menu.setOnMenuItemClickListener(item -> {
            database.addReaction(messageId, item.getTitle().toString());
            renderMessages();
            return true;
        });
        menu.show();
    }

    private void publishMessage() {
        String text = composer.getText().toString().trim();
        if (text.isEmpty() && selectedPhoto == null) {
            Toast.makeText(this, "Ajoute un texte ou une photo", Toast.LENGTH_SHORT).show();
            return;
        }
        database.addMessage(text, selectedPhoto == null ? null : selectedPhoto.toString());
        composer.setText("");
        selectedPhoto = null;
        NotificationHelper.show(this, "Message publié", "Ton message est maintenant sur le mur.");
        buildUi();
    }

    private void openPhotoPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_IMAGE || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        try {
            selectedPhoto = sanitizePhoto(data.getData());
            if (selectedPreview != null) {
                selectedPreview.setImageURI(selectedPhoto);
                selectedPreview.setVisibility(View.VISIBLE);
            }
        } catch (Exception error) {
            selectedPhoto = null;
            Toast.makeText(this, "Impossible d’anonymiser cette photo. Choisis-en une autre.", Toast.LENGTH_LONG).show();
        }
    }

    private Uri sanitizePhoto(Uri source) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream input = getContentResolver().openInputStream(source)) { BitmapFactory.decodeStream(input, null, bounds); }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2;
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream input = getContentResolver().openInputStream(source)) { bitmap = BitmapFactory.decodeStream(input, null, options); }
        if (bitmap == null) throw new IllegalArgumentException("Image invalide");
        try (InputStream input = getContentResolver().openInputStream(source)) {
            ExifInterface exif = new ExifInterface(input);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            Matrix matrix = new Matrix();
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) matrix.postRotate(90);
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_180) matrix.postRotate(180);
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_270) matrix.postRotate(270);
            else if (orientation == ExifInterface.ORIENTATION_FLIP_HORIZONTAL) matrix.preScale(-1, 1);
            if (!matrix.isIdentity()) {
                Bitmap oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
                if (oriented != bitmap) bitmap.recycle();
                bitmap = oriented;
            }
        }
        File directory = new File(getFilesDir(), "anonymous-photos");
        if (!directory.exists() && !directory.mkdirs()) throw new IllegalStateException("Dossier indisponible");
        File destination = new File(directory, java.util.UUID.randomUUID() + ".jpg");
        try (FileOutputStream output = new FileOutputStream(destination)) {
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 82, output)) throw new IllegalStateException("Encodage impossible");
        } finally { bitmap.recycle(); }
        return Uri.fromFile(destination);
    }

    private void askForNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            new Handler(Looper.getMainLooper()).postDelayed(() -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 88), 500);
        }
    }

    private TextView label(String text, int size, int color, int style) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.DEFAULT, style);
        return view;
    }

    private Button button(String text, int background, int foreground) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(13);
        button.setTextColor(foreground);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setPadding(dp(8), 0, dp(8), 0);
        button.setBackground(round(background, dp(14)));
        return button;
    }

    private LinearLayout card(int background) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(12));
        card.setBackground(round(background, dp(20)));
        return card;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private LinearLayout.LayoutParams fullWidth(int bottomMargin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, bottomMargin);
        return params;
    }

    private int soften(int color) {
        return Color.argb(170, Color.red(color), Color.green(color), Color.blue(color));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
