package com.networkglitch.common;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Properties;

public class Config {
    public static final String ModName = "joinleavemessages";
    public static final String ConfigLocation = "config/";
    private final Properties prop = new Properties();
    private final Path configFile;

    public Config() {
        this(Paths.get(ConfigLocation));
    }

    /**
     * @param configDir directory holding joinleavemessages.properties (created with defaults if missing)
     */
    public Config(Path configDir) {
        this.configFile = configDir.resolve(ModName + ".properties");
        try {
            LoadConfigFromFile();
            if (GetBool(Definitions.ConfigKeys.DEBUG)) Logging.EnableDebug();
        } catch (IOException e) {
            Logging.error("Unable to process config file");
            Logging.info(String.valueOf(e.getMessage()));
            Logging.info(Arrays.toString(e.getStackTrace()));
        }
    }

    public boolean BlockMessage(String key) {
        return switch (key) {
            case Definitions.MessageKeys.PlayerJoined,
                    Definitions.MessageKeys.PlayerLeft,
                    Definitions.MessageKeys.PlayerRenamed -> true;
            default -> false;
        };
    }


    public String SendPrivateMessage(String playerName) {
        return SendPrivateMessage(playerName, false);

    }

    public String SendPrivateMessage(String playerName, boolean isFirst) {
        if (isFirst && GetBool(Definitions.ConfigKeys.PrivateFirstJoinEnabled))
            return ReplaceName(GetString(Definitions.ConfigKeys.PrivateFirstJoinMessageText), playerName);

        if (GetBool(Definitions.ConfigKeys.PrivateJoinEnabled))
            return ReplaceName(GetString(Definitions.ConfigKeys.PrivateJoinMessageText), playerName);

        return null;
    }
    public Definitions.SendMessageResponse SendLeavingMessage(String playerName) {
        if (!GetBool(Definitions.ConfigKeys.PlayerLeftEnabled)) return new Definitions.SendMessageResponse(false);
        if (GetBool(Definitions.ConfigKeys.CustomLeaveMessageEnabled))
            return new Definitions.SendMessageResponse(null,
                    ReplaceName(GetString(Definitions.ConfigKeys.CustomLeaveMessageText), playerName));

        return new Definitions.SendMessageResponse(Definitions.MessageKeys.PlayerLeft, null);
    }

    public Definitions.SendMessageResponse SendJoinMessage(String playerName, String oldName) {
        if (oldName == null) {
            var firstJoinResponse = this.HandleFirstJoin(playerName);
            if (firstJoinResponse.getSendMessage()) return firstJoinResponse;
        }

        if (!playerName.equals(oldName) && oldName != null) {
            var renameResponse = this.HandleRename(playerName, oldName);
            if (renameResponse.getSendMessage()) return renameResponse;
        }

        if (!GetBool(Definitions.ConfigKeys.PlayerJoinedEnabled)) return new Definitions.SendMessageResponse(false);
        if (GetBool(Definitions.ConfigKeys.CustomJoinMessageEnabled))
            return new Definitions.SendMessageResponse(null,
                    ReplaceName(GetString(Definitions.ConfigKeys.CustomJoinMessageText), playerName));


        return new Definitions.SendMessageResponse(Definitions.MessageKeys.PlayerJoined, null);
    }

    private Definitions.SendMessageResponse HandleFirstJoin(String playerName) {
        if (!GetBool(Definitions.ConfigKeys.FirstPlayerJoinedEnabled))
            return new Definitions.SendMessageResponse(false);
        if (GetBool(Definitions.ConfigKeys.CustomFirstJoinMessageEnabled))
            return new Definitions.SendMessageResponse(null,
                    ReplaceName(GetString(Definitions.ConfigKeys.CustomFirstJoinMessageText), playerName));

        return new Definitions.SendMessageResponse(Definitions.MessageKeys.PlayerJoined, null);
    }

    private Definitions.SendMessageResponse HandleRename(String playerName, String oldName) {
        if (!GetBool(Definitions.ConfigKeys.PlayerRenamedEnabled))
            return new Definitions.SendMessageResponse(false);
        if (GetBool(Definitions.ConfigKeys.CustomRenameMessageEnabled))
            return new Definitions.SendMessageResponse(null,
                    ReplaceName(GetString(Definitions.ConfigKeys.CustomRenameMessageText), playerName, oldName));

        return new Definitions.SendMessageResponse(Definitions.MessageKeys.PlayerRenamed, null);
    }

    private static String ReplaceName(String message, String name) {
        return message.replace("%p", name);
    }
    private static String ReplaceName(String message, String name, String oldName) {
        if(oldName == null) return ReplaceName(message, name);
        return ReplaceName(message, name).replace("%o", oldName);
    }

    private Integer GetInteger(String key) {
        var keyValue = Get(key);
        if (keyValue == null) return 0;
        return Integer.parseInt(keyValue);
    }

    private String GetString(String key) {
        return Get(key);
    }

    private Boolean GetBool(String key) {
        var keyValue = Get(key);
        if (keyValue == null) return false;
        return Boolean.parseBoolean(keyValue);
    }

    private void LoadConfigFromFile() throws IOException {
        if (!Files.exists(configFile)) {
            LoadInternal();
            CopyInternal();
            return;
        }
        LoadProperties(prop, Files.readAllBytes(configFile));
    }

    /**
     * Load a .properties file as UTF-8 so non-Latin text (Korean, Japanese, Chinese, Cyrillic, ...) works.
     * java.util.Properties#load(InputStream) always decodes ISO-8859-1, which garbled such text
     * (https://github.com/Phelms215/JoinLeaveMessages/issues/1). Files that are not valid UTF-8
     * (e.g. hand-saved in Latin-1 with a raw section sign) fall back to ISO-8859-1, and
     * backslash-u escapes keep working either way.
     */
    static void LoadProperties(Properties target, byte[] bytes) throws IOException {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException notUtf8) {
            Logging.info("Config file is not valid UTF-8, reading it as ISO-8859-1");
            text = new String(bytes, StandardCharsets.ISO_8859_1);
        }
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') text = text.substring(1); // strip UTF-8 BOM
        try (Reader reader = new StringReader(text)) {
            target.load(reader);
        }
    }

    private void CopyInternal() {
        try (InputStream stream = Config.class.getClassLoader().getResourceAsStream(ModName + ".properties")) {
            if (stream == null) throw new FileNotFoundException(ModName + ".properties");
            Path parent = configFile.getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.write(configFile, stream.readAllBytes());
        } catch (Exception exception) {
            Logging.info("Unable to copy config file from jar to folder");
        }
    }

    private void LoadInternal() {
        try (InputStream stream = Config.class.getClassLoader().getResourceAsStream(ModName + ".properties")) {
            if (stream == null) throw new FileNotFoundException(ModName + ".properties");
            LoadProperties(prop, stream.readAllBytes());
        } catch (Exception exception) {
            Logging.info("Unable to find config file in resource folder of jar");
        }
    }

    private String Get(String key) {
        if (!prop.containsKey(key)) {
            Logging.info("unable to find config key " + key);
            return null;
        }
        return prop.getProperty(key);
    }


}
