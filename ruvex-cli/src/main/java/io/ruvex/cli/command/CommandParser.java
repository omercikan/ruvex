package io.ruvex.cli.command;

public class CommandParser {

    public String[] parse(String line) {
        return line.trim().split("\\s+");
    }
}
