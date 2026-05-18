package com.app.command;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CommandParser {

    private static final Pattern USER_COMMAND =
            Pattern.compile("^(LOGIN|LOGOUT|DATA_MODIFY)\\(\\s*([^)\\s]+)\\s*\\)$");

    private static final Pattern VOID_COMMAND =
            Pattern.compile("^(STATS|EXIT)\\(\\s*\\)$");

    public Optional<Command> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }

        String line = raw.strip();

        Matcher m = USER_COMMAND.matcher(line);
        if (m.matches()) {
            return Optional.of(new Command(CommandType.valueOf(m.group(1)), m.group(2)));
        }

        m = VOID_COMMAND.matcher(line);
        if (m.matches()) {
            return Optional.of(new Command(CommandType.valueOf(m.group(1)), null));
        }

        return Optional.empty();
    }
}
