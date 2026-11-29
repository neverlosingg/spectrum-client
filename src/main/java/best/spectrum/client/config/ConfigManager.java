/*
 * Copyright (c) 2026 Spectrum Development
 * Licensed under CC BY-NC-SA 4.0. See LICENSE for details.
 * SPDX-License-Identifier: CC-BY-NC-SA-4.0
 */

package best.spectrum.client.config;

import best.spectrum.client.SpectrumClient;
import best.spectrum.client.module.Module;
import best.spectrum.client.module.ModuleManager;
import best.spectrum.client.module.input.Keybind;
import best.spectrum.client.module.setting.Setting;
import best.spectrum.client.module.setting.SettingGroup;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.Strictness;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class ConfigManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(SpectrumClient.MOD_ID);
    private static final Gson GSON = new GsonBuilder()
            .setStrictness(Strictness.STRICT)
            .setPrettyPrinting()
            .serializeNulls()
            .create();
    private static final Pattern CONFIG_NAME = Pattern.compile("[a-z0-9_-]+");
    private static final String JSON_EXTENSION = ".json";
    private static final char DEFAULT_PREFIX = '.';
    private static ConfigManager instance;

    private final ModuleManager modules;
    private final Path activeFile;
    private final Path clientFile;
    private final Path savedConfigs;
    private char prefix = DEFAULT_PREFIX;
    private boolean activeBackupRequired;

    public static void init() {
        if (instance == null) {
            Path directory = FabricLoader.getInstance().getConfigDir().resolve(SpectrumClient.MOD_ID);
            instance = new ConfigManager(directory, ModuleManager.registerModules());
            instance.restoreStartup();
        }
    }

    public static ConfigManager getInstance() {
        if (instance == null) {
            throw new IllegalStateException("Config manager has not been initialized");
        }
        return instance;
    }

    public static void saveOnShutdown() {
        if (instance != null) {
            instance.saveActiveAndLog();
        }
    }

    private ConfigManager(Path directory, ModuleManager modules) {
        this.modules = modules;
        activeFile = directory.resolve("config.json");
        clientFile = directory.resolve("client.json");
        savedConfigs = directory.resolve("configs");
    }

    public char prefix() {
        return prefix;
    }

    public void saveConfig(String name) throws IOException {
        writeJson(savedConfigPath(name), encodeModules());
    }

    public LoadResult loadConfig(String name) throws IOException {
        JsonObject encoded = readJson(savedConfigPath(name));
        List<String> skipped = applyModules(encoded);
        try {
            saveActive();
            return new LoadResult(skipped, null);
        } catch (IOException failure) {
            return new LoadResult(skipped, failure);
        }
    }

    public void removeConfig(String name) throws IOException {
        Path file = savedConfigPath(name);
        requireRegularFile(file);
        Files.delete(file);
    }

    public List<String> listConfigs() throws IOException {
        try (Stream<Path> files = Files.list(savedConfigs)) {
            return files.filter(Files::isRegularFile)
                    .map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(JSON_EXTENSION))
                    .map(name -> name.substring(0, name.length() - JSON_EXTENSION.length()))
                    .filter(name -> CONFIG_NAME.matcher(name).matches())
                    .sorted()
                    .toList();
        } catch (UncheckedIOException failure) {
            throw failure.getCause();
        }
    }

    private void restoreStartup() {
        try {
            Files.createDirectories(savedConfigs);
        } catch (IOException failure) {
            LOGGER.error("Could not create saved configs directory {}", savedConfigs, failure);
        }

        StartupFile client = readStartup(clientFile);
        prefix = readPrefix(client.encoded().get("prefix"));
        if (!client.backupRequired()) {
            JsonObject encoded = new JsonObject();
            encoded.addProperty("prefix", String.valueOf(prefix));
            try {
                writeJson(clientFile, encoded);
            } catch (IOException failure) {
                LOGGER.error("Could not write client settings to {}", clientFile, failure);
            }
        }

        StartupFile active = readStartup(activeFile);
        activeBackupRequired = active.backupRequired();
        applyModules(active.encoded());
        if (!activeBackupRequired) {
            saveActiveAndLog();
        }
    }

    private Path savedConfigPath(String name) {
        if (name == null || !CONFIG_NAME.matcher(name).matches()) {
            throw new IllegalArgumentException("Config names use a-z, 0-9, - or _.");
        }
        return savedConfigs.resolve(name + JSON_EXTENSION);
    }

    private List<String> applyModules(JsonObject encoded) {
        List<ModuleState> states = new ArrayList<>();
        for (Module module : modules.modules()) {
            JsonObject entry = objectOrEmpty(encoded.get(module.id()));
            JsonObject settings = objectOrEmpty(entry.get("settings"));
            List<Runnable> updates = new ArrayList<>();
            for (SettingGroup group : module.groups()) {
                for (Setting<?> setting : group.settings()) {
                    updates.add(SettingsJsonCodec.decode(setting, settings.get(setting.id())));
                }
            }
            Keybind bind = SettingsJsonCodec.decodeKeybind(entry.get("keybind"), Keybind.UNBOUND);
            boolean enabled = module.enabledByDefault();
            if (entry.get("enabled") instanceof JsonPrimitive value && value.isBoolean()) {
                enabled = value.getAsBoolean();
            }
            states.add(new ModuleState(module, enabled, bind, updates));
        }

        for (ModuleState state : states) {
            state.settings().forEach(Runnable::run);
            modules.setKeybind(state.module(), state.bind());
        }

        List<String> skipped = new ArrayList<>();
        for (ModuleState state : states) {
            try {
                modules.setEnabled(state.module(), state.enabled());
            } catch (RuntimeException | Error failure) {
                LOGGER.error("Could not restore enabled state for module {}", state.module().id(), failure);
                skipped.add(state.module().name());
            }
        }
        return List.copyOf(skipped);
    }

    private JsonObject encodeModules() {
        JsonObject encoded = new JsonObject();
        for (Module module : modules.modules()) {
            JsonObject settings = new JsonObject();
            for (SettingGroup group : module.groups()) {
                for (Setting<?> setting : group.settings()) {
                    settings.add(setting.id(), SettingsJsonCodec.encode(setting));
                }
            }
            JsonObject entry = new JsonObject();
            entry.addProperty("enabled", module.isEnabled());
            entry.add("keybind", SettingsJsonCodec.encodeKeybind(module.keybind()));
            entry.add("settings", settings);
            encoded.add(module.id(), entry);
        }
        return encoded;
    }

    private void saveActiveAndLog() {
        try {
            saveActive();
        } catch (IOException failure) {
            LOGGER.error("Could not write module config to {}", activeFile, failure);
        }
    }

    private void saveActive() throws IOException {
        if (activeBackupRequired) {
            try {
                backup(activeFile);
            } catch (NoSuchFileException missing) {
                if (!Files.notExists(activeFile, LinkOption.NOFOLLOW_LINKS)) {
                    throw missing;
                }
            }
            activeBackupRequired = false;
        }
        writeJson(activeFile, encodeModules());
    }

    private static char readPrefix(JsonElement encoded) {
        if (encoded instanceof JsonPrimitive value && value.isString()) {
            String text = value.getAsString();
            if (text.length() == 1) {
                char candidate = text.charAt(0);
                if (candidate >= '!' && candidate <= '~' && candidate != '/' && !Character.isLetterOrDigit(candidate)) {
                    return candidate;
                }
            }
        }
        return DEFAULT_PREFIX;
    }

    private static JsonObject objectOrEmpty(JsonElement encoded) {
        return encoded instanceof JsonObject object ? object : new JsonObject();
    }

    private static StartupFile readStartup(Path file) {
        try {
            return new StartupFile(readJson(file), false);
        } catch (IOException unreadable) {
            if (unreadable instanceof NoSuchFileException && Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) {
                return new StartupFile(new JsonObject(), false);
            }
            LOGGER.error("Could not read config from {}", file, unreadable);
            try {
                Path backup = backup(file);
                LOGGER.warn("Backed up unreadable config to {}", backup);
                return new StartupFile(new JsonObject(), false);
            } catch (IOException failure) {
                LOGGER.error("Could not back up unreadable config {}. Preserving the original", file, failure);
                return new StartupFile(new JsonObject(), true);
            }
        }
    }

    private static Path backup(Path file) throws IOException {
        requireRegularFile(file);
        Path backup = Files.createTempFile(file.getParent(), file.getFileName() + ".", ".bak");
        try {
            return Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException failure) {
            Files.deleteIfExists(backup);
            throw failure;
        }
    }

    private static JsonObject readJson(Path file) throws IOException {
        requireRegularFile(file);
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonElement encoded = GSON.fromJson(reader, JsonElement.class);
            if (encoded instanceof JsonObject object) {
                return object;
            }
            throw new IOException("Expected a JSON object in " + file);
        } catch (JsonParseException failure) {
            throw new IOException("Invalid JSON in " + file, failure);
        }
    }

    private static void requireRegularFile(Path file) throws IOException {
        if (!Files.readAttributes(file, BasicFileAttributes.class).isRegularFile()) {
            throw new IOException("Expected a regular file at " + file);
        }
    }

    private static void writeJson(Path file, JsonObject encoded) throws IOException {
        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), ".spectrum-", ".tmp");
        try {
            Files.writeString(temporary, GSON.toJson(encoded) + "\n");
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public record LoadResult(List<String> skippedTransitions, IOException activeWriteFailure) {
    }

    private record StartupFile(JsonObject encoded, boolean backupRequired) {
    }

    private record ModuleState(Module module, boolean enabled, Keybind bind, List<Runnable> settings) {
    }
}
