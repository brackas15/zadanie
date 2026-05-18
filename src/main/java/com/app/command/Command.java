package com.app.command;

public record Command(CommandType type, String userId) {
}
