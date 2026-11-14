package io.ruvex.cli.terminal;

import org.jline.reader.*;
import org.jline.reader.impl.*;
import org.jline.terminal.*;
import org.jline.terminal.impl.*;

import java.io.IOException;

public class CliTerminal implements AutoCloseable {

    private final Terminal terminal;
    private final LineReader reader;

    private static final String BLUE = "\u001B[38;5;75m";
    private static final String RESET = "\u001B[0m";

    public CliTerminal() throws IOException {
        this.terminal = TerminalBuilder.builder()
                .system(true)
                .build();

        this.reader = LineReaderBuilder.builder()
                .terminal(terminal)
                .build();
    }

    public String readLine(String prompt) {
        return reader.readLine(prompt);
    }

    public void printBanner() {
        System.out.println(BLUE + """
                 ____  _   _ _   _______  __
                |  _ \\| | | | | | | ____| \\/ /
                | |_) | | | | | | |  _|   \\  /
                |  _ <| |_| | |_| | |___  /  \\
                |_| \\_\\\\___/ \\___/|_____|/_/\\_\\
                
                          RUVEX CLI
                      In-Memory Key-Value Store
                -----------------------------------
                """ + RESET);
    }

    @Override
    public void close() throws Exception {
        terminal.close();
    }
}
