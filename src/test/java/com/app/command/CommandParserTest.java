package com.app.command;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class CommandParserTest {

    private final CommandParser parser = new CommandParser();

    @Test
    void parse_login() {
        var cmd = parser.parse("LOGIN(alice)").orElseThrow();
        assertEquals(CommandType.LOGIN, cmd.type());
        assertEquals("alice", cmd.userId());
    }

    @Test
    void parse_logout() {
        var cmd = parser.parse("LOGOUT(bob)").orElseThrow();
        assertEquals(CommandType.LOGOUT, cmd.type());
        assertEquals("bob", cmd.userId());
    }

    @Test
    void parse_dataModify() {
        var cmd = parser.parse("DATA_MODIFY(user_99)").orElseThrow();
        assertEquals(CommandType.DATA_MODIFY, cmd.type());
        assertEquals("user_99", cmd.userId());
    }

    @Test
    void parse_stats() {
        var cmd = parser.parse("STATS()").orElseThrow();
        assertEquals(CommandType.STATS, cmd.type());
        assertNull(cmd.userId());
    }

    @Test
    void parse_exit() {
        var cmd = parser.parse("EXIT()").orElseThrow();
        assertEquals(CommandType.EXIT, cmd.type());
    }

    @Test
    void parse_withSurroundingWhitespace_isAccepted() {
        var cmd = parser.parse("  LOGIN( alice )  ").orElseThrow();
        assertEquals("alice", cmd.userId());
    }

    @Test
    void parse_null_returnsEmpty() {
        assertTrue(parser.parse(null).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "INVALID(user)",       // unknown command name
            "LOGIN",               // missing parentheses
            "login(user)",         // lowercase not accepted
            "LOGIN()",             // missing user_id
            "STATS(extra)",        // unexpected argument
            "LOGIN(a b)"           // space inside user_id
    })
    void parse_invalidInput_returnsEmpty(String input) {
        assertTrue(parser.parse(input).isEmpty(), "Expected empty for: " + input);
    }
}