package io.ruvex.cli.terminal;

import org.jline.reader.*;
import org.jline.reader.impl.*;
import org.jline.terminal.*;
import org.jline.terminal.impl.*;

import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class CliTerminal implements AutoCloseable {

    private final Scanner scanner = new Scanner(
            System.in,
            StandardCharsets.UTF_8
    );

    private static final String BLUE = "\u001B[38;5;75m";
    private static final String RESET = "\u001B[0m";

    public String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine();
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
    }
}
