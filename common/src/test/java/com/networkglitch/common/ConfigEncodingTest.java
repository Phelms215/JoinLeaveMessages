package com.networkglitch.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Regression tests for https://github.com/Phelms215/JoinLeaveMessages/issues/1 (Korean text was garbled). */
class ConfigEncodingTest {

    private static final String KOREAN = "환영합니다 %p님! 서버에 오신 것을 환영해요"; // 환영합니다 %p님! 서버에 오신 것을 환영해요

    private static Path write(Path dir, String body, java.nio.charset.Charset cs) throws Exception {
        Path file = dir.resolve("joinleavemessages.properties");
        Files.write(file, body.getBytes(cs));
        return file;
    }

    @Test
    void koreanUtf8ConfigIsReadCorrectly(@TempDir Path dir) throws Exception {
        write(dir, "join_message_enabled = true\ncustom_join_message = true\ncustom_join_message_text = " + KOREAN + "\n", StandardCharsets.UTF_8);
        var response = new Config(dir).SendJoinMessage("철수", "철수");
        assertTrue(response.getSendMessage());
        assertEquals(KOREAN.replace("%p", "철수"), response.getCustomMessage());
    }

    @Test
    void utf8BomIsIgnored(@TempDir Path dir) throws Exception {
        write(dir, "﻿leave_message_enabled = true\ncustom_leave_message = true\ncustom_leave_message_text = §e" + KOREAN + "\n", StandardCharsets.UTF_8);
        var response = new Config(dir).SendLeavingMessage("Steve");
        assertTrue(response.getSendMessage());
        assertEquals("§e" + KOREAN.replace("%p", "Steve"), response.getCustomMessage());
    }

    @Test
    void latin1ConfigStillWorks(@TempDir Path dir) throws Exception {
        // A file saved as ISO-8859-1 with a raw section sign (not valid UTF-8) must keep working.
        write(dir, "leave_message_enabled = true\ncustom_leave_message = true\ncustom_leave_message_text = §e%p left\n", StandardCharsets.ISO_8859_1);
        assertEquals("§eSteve left", new Config(dir).SendLeavingMessage("Steve").getCustomMessage());
    }

    @Test
    void unicodeEscapesStillWork(@TempDir Path dir) throws Exception {
        write(dir, "leave_message_enabled = true\ncustom_leave_message = true\ncustom_leave_message_text = \\u00a7e\\uC548\\uB155 %p\n", StandardCharsets.US_ASCII);
        assertEquals("§e안녕 Steve", new Config(dir).SendLeavingMessage("Steve").getCustomMessage());
    }

    @Test
    void missingConfigIsCreatedFromDefaults(@TempDir Path dir) throws Exception {
        Path sub = dir.resolve("config");
        var config = new Config(sub);
        assertTrue(Files.exists(sub.resolve("joinleavemessages.properties")));
        // Defaults: vanilla join/leave messages are suppressed and nothing custom is sent.
        assertFalse(config.SendLeavingMessage("Steve").getSendMessage());
        assertTrue(config.BlockMessage(Definitions.MessageKeys.PlayerJoined));
    }
}
