package dev.hanenashi.opule;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.WindowInsets;
import android.webkit.MimeTypeMap;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import org.mozilla.geckoview.AllowOrDeny;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoRuntimeSettings;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoSession.PromptDelegate;
import org.mozilla.geckoview.GeckoView;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends ComponentActivity {
    private static final String HOME = "https://opu.peklo.biz/";
    private static final String EXTENSION = "resource://android/assets/web_extensions/opule/";
    private static final String EXTENSION_ID = "opule@hanenashi.dev";

    private static GeckoRuntime runtime;
    private GeckoSession session;
    private boolean canGoBack;
    private PromptDelegate.FilePrompt pendingFile;
    private GeckoResult<PromptDelegate.PromptResponse> pendingFileResult;
    private final ExecutorService pickerIo = Executors.newSingleThreadExecutor();
    private File pickerDirectory;
    private final ActivityResultLauncher<Intent> picker = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), this::onPickerResult);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        GeckoView view = new GeckoView(this);
        FrameLayout root = new FrameLayout(this);
        root.addView(view);
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                var padding = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(padding.left, padding.top, padding.right, padding.bottom);
                return WindowInsets.CONSUMED;
            });
        } else {
            root.setFitsSystemWindows(true);
        }
        setContentView(root);

        if (runtime == null) {
            runtime = GeckoRuntime.create(getApplicationContext(), new GeckoRuntimeSettings.Builder()
                    .loginAutofillEnabled(false)
                    .build());
        }
        session = new GeckoSession();
        session.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override
            public void onCanGoBack(GeckoSession source, boolean value) {
                canGoBack = value;
            }

            @Override
            public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession source, LoadRequest request) {
                Uri uri = Uri.parse(request.uri);
                if (isOpu(uri) && request.target != TARGET_WINDOW_NEW) {
                    return GeckoResult.fromValue(AllowOrDeny.ALLOW);
                }
                if (request.hasUserGesture && isWebLink(uri)) {
                    openExternal(uri);
                }
                return GeckoResult.fromValue(AllowOrDeny.DENY);
            }
        });
        session.setPromptDelegate(new PromptDelegate() {
            @Override
            public GeckoResult<PromptResponse> onChoicePrompt(GeckoSession source, ChoicePrompt prompt) {
                return showChoices(prompt);
            }

            @Override
            public GeckoResult<PromptResponse> onAlertPrompt(GeckoSession source, AlertPrompt prompt) {
                GeckoResult<PromptResponse> result = new GeckoResult<>();
                new AlertDialog.Builder(MainActivity.this).setMessage(prompt.message)
                        .setPositiveButton(android.R.string.ok, null)
                        .setOnDismissListener(dialog -> {
                            if (!prompt.isComplete()) result.complete(prompt.dismiss());
                        }).show();
                return result;
            }

            @Override
            public GeckoResult<PromptResponse> onButtonPrompt(GeckoSession source, ButtonPrompt prompt) {
                GeckoResult<PromptResponse> result = new GeckoResult<>();
                new AlertDialog.Builder(MainActivity.this).setMessage(prompt.message)
                        .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                            if (!prompt.isComplete()) result.complete(prompt.confirm(ButtonPrompt.Type.POSITIVE));
                        })
                        .setNegativeButton(android.R.string.cancel, null)
                        .setOnDismissListener(dialog -> {
                            if (!prompt.isComplete()) result.complete(prompt.dismiss());
                        }).show();
                return result;
            }

            @Override
            public GeckoResult<PromptResponse> onFilePrompt(GeckoSession source, FilePrompt prompt) {
                return pickFiles(prompt);
            }
        });
        session.open(runtime);
        view.setSession(session);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (canGoBack) session.goBack();
                else moveTaskToBack(true);
            }
        });
        startOpule();
    }

    private void startOpule() {
        runtime.getWebExtensionController().ensureBuiltIn(EXTENSION, EXTENSION_ID).accept(
                extension -> runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) session.loadUri(HOME);
                }),
                error -> runOnUiThread(() -> {
                    Log.e("OPULE", "Bundled extension registration failed", error);
                    if (isFinishing() || isDestroyed()) return;
                    new AlertDialog.Builder(this).setMessage(R.string.boot_error)
                            .setPositiveButton(R.string.retry, (dialog, button) -> startOpule())
                            .setNegativeButton(android.R.string.cancel, (dialog, button) -> finish())
                            .setOnCancelListener(dialog -> finish()).show();
                }));
    }

    private static boolean isWebLink(Uri uri) {
        return ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                && uri.getHost() != null && uri.getUserInfo() == null;
    }

    private static boolean isOpu(Uri uri) {
        return isWebLink(uri) && "https".equalsIgnoreCase(uri.getScheme())
                && "opu.peklo.biz".equalsIgnoreCase(uri.getHost())
                && (uri.getPort() == -1 || uri.getPort() == 443);
    }

    private void openExternal(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE));
        } catch (ActivityNotFoundException error) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show();
        }
    }

    private GeckoResult<PromptDelegate.PromptResponse> pickFiles(PromptDelegate.FilePrompt prompt) {
        if (pendingFile != null) return GeckoResult.fromValue(prompt.dismiss());
        boolean multiple = prompt.type == PromptDelegate.FilePrompt.Type.MULTIPLE;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, multiple);
        String[] types = documentTypes(prompt.mimeTypes);
        intent.setType(types.length == 1 ? types[0] : "*/*");
        if (types.length > 1) intent.putExtra(Intent.EXTRA_MIME_TYPES, types);
        GeckoResult<PromptDelegate.PromptResponse> result = new GeckoResult<>();
        pendingFile = prompt;
        pendingFileResult = result;
        try {
            picker.launch(intent);
        } catch (ActivityNotFoundException error) {
            finishPicker(Collections.emptyList());
        }
        return result;
    }

    private static String[] documentTypes(String[] accept) {
        var types = new LinkedHashSet<String>();
        if (accept != null) {
            for (String value : accept) {
                String type = value.trim().toLowerCase(Locale.ROOT);
                // OPU's file inputs specify extensions. Android's picker expects MIME types.
                if (type.startsWith(".")) {
                    type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(type.substring(1));
                }
                if (type != null && type.indexOf('/') > 0) types.add(type);
            }
        }
        return types.toArray(new String[0]);
    }

    private void onPickerResult(ActivityResult result) {
        List<Uri> files = new ArrayList<>();
        Intent data = result.getData();
        if (result.getResultCode() == RESULT_OK && data != null) {
            var clip = data.getClipData();
            if (clip == null) addDocument(files, data.getData());
            else {
                for (int i = 0; i < clip.getItemCount(); i++) addDocument(files, clip.getItemAt(i).getUri());
            }
        }
        if (files.isEmpty()) {
            finishPicker(files);
            return;
        }
        var prompt = pendingFile;
        if (prompt == null) return;
        pickerIo.execute(() -> {
            List<Uri> localFiles;
            try {
                localFiles = stageDocuments(files);
            } catch (IOException | RuntimeException error) {
                runOnUiThread(() -> {
                    if (pendingFile != prompt) return;
                    finishPicker(Collections.emptyList());
                    Toast.makeText(this, R.string.file_error, Toast.LENGTH_SHORT).show();
                });
                return;
            }
            runOnUiThread(() -> {
                if (pendingFile == prompt) finishPicker(localFiles);
            });
        });
    }

    private static void addDocument(List<Uri> files, Uri uri) {
        if (uri != null && "content".equals(uri.getScheme())) files.add(uri);
    }

    private List<Uri> stageDocuments(List<Uri> documents) throws IOException {
        // GeckoView resolves file prompts to paths. Downloads and other SAF providers may only grant a stream.
        if (pickerDirectory == null) {
            pickerDirectory = Files.createTempDirectory(getCacheDir().toPath(), "opule-picker-").toFile();
        }
        File batch = Files.createTempDirectory(pickerDirectory.toPath(), "batch-").toFile();
        List<Uri> local = new ArrayList<>();
        try {
            for (Uri doc : documents) {
                File folder = Files.createTempDirectory(batch.toPath(), "file-").toFile();
                File file = new File(folder, documentName(doc));
                try (var input = getContentResolver().openInputStream(doc)) {
                    if (input == null) throw new IOException("Document is unavailable");
                    Files.copy(input, file.toPath());
                }
                local.add(Uri.fromFile(file));
            }
            return local;
        } catch (IOException | RuntimeException error) {
            deletePickerFiles(batch);
            throw error;
        }
    }

    private String documentName(Uri document) {
        String name = "";
        try (var cursor = getContentResolver().query(document, new String[]{OpenableColumns.DISPLAY_NAME},
                null, null, null)) {
            if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) name = cursor.getString(0);
        }
        name = name.replace('/', '_').replace('\\', '_').replace('\0', '_');
        return name.isEmpty() || name.equals(".") || name.equals("..") ? "soubor" : name;
    }

    private static void deletePickerFiles(File directory) {
        if (directory == null) return;
        File[] children = directory.listFiles();
        if (children != null) {
            for (File child : children) deletePickerFiles(child);
        }
        // Cache files can also be reclaimed by Android if the process ends unexpectedly.
        directory.delete();
    }

    private void finishPicker(List<Uri> files) {
        if (pendingFile == null) return;
        var prompt = pendingFile;
        var result = pendingFileResult;
        pendingFile = null;
        pendingFileResult = null;
        if (!prompt.isComplete()) {
            result.complete(files.isEmpty() ? prompt.dismiss()
                    : prompt.confirm(getApplicationContext(), files.toArray(new Uri[0])));
        }
    }

    private GeckoResult<PromptDelegate.PromptResponse> showChoices(PromptDelegate.ChoicePrompt prompt) {
        List<PromptDelegate.ChoicePrompt.Choice> choices = new ArrayList<>();
        collectChoices(prompt.choices, choices);
        if (choices.isEmpty()) return GeckoResult.fromValue(prompt.dismiss());

        String[] labels = new String[choices.size()];
        boolean[] checked = new boolean[choices.size()];
        int selected = -1;
        for (int i = 0; i < choices.size(); i++) {
            labels[i] = choices.get(i).label;
            checked[i] = choices.get(i).selected;
            if (checked[i]) selected = i;
        }
        GeckoResult<PromptDelegate.PromptResponse> result = new GeckoResult<>();
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(prompt.title)
                .setNegativeButton(android.R.string.cancel, null)
                .setOnDismissListener(dialog -> {
                    if (!prompt.isComplete()) result.complete(prompt.dismiss());
                });
        if (prompt.type == PromptDelegate.ChoicePrompt.Type.MULTIPLE) {
            builder.setMultiChoiceItems(labels, checked, (dialog, index, value) -> checked[index] = value)
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                        List<String> ids = new ArrayList<>();
                        for (int i = 0; i < checked.length; i++) {
                            if (checked[i]) ids.add(choices.get(i).id);
                        }
                        if (!prompt.isComplete()) result.complete(prompt.confirm(ids.toArray(new String[0])));
                    });
        } else {
            builder.setSingleChoiceItems(labels, selected, (dialog, index) -> {
                if (!prompt.isComplete()) result.complete(prompt.confirm(choices.get(index)));
                dialog.dismiss();
            });
        }
        builder.show();
        return result;
    }

    private static void collectChoices(PromptDelegate.ChoicePrompt.Choice[] source,
            List<PromptDelegate.ChoicePrompt.Choice> choices) {
        for (var choice : source) {
            if (choice.disabled || choice.separator) continue;
            if (choice.items == null) choices.add(choice);
            else collectChoices(choice.items, choices);
        }
    }

    @Override
    protected void onDestroy() {
        finishPicker(Collections.emptyList());
        if (session != null) session.close();
        pickerIo.execute(() -> deletePickerFiles(pickerDirectory));
        pickerIo.shutdown();
        super.onDestroy();
    }
}
