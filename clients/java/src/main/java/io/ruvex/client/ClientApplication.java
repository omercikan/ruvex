package io.ruvex.client;

import java.io.IOException;

public class ClientApplication {
    public static void main(String[] args) {
        // Connect to the Ruvex server and automatically close the connection when finished.
        try (RuvexClient client = new RuvexClient("localhost", 6379)) {

            // Check server connectivity.
            System.out.println("PING: " + client.ping());

            // Store a key-value pair.
            client.set("username", "Omer");

            // Retrieve the stored value.
            System.out.println("GET: " + client.get("username"));

            // Check whether the key exists.
            System.out.println("EXISTS: " + client.exists("username"));

            // Get the total number of stored keys.
            System.out.println("SIZE: " + client.dbSize());

            // Set an expiration time of 300 seconds for the key.
            System.out.println("EXPIRE: " + client.expire("username", 300L));

            // Get the remaining time before the key expires.
            System.out.println("TTL: " + client.ttl("username"));

            // Remove the expiration time from the key.
            System.out.println("PERSIST: " + client.persist("username"));

            // Check the TTL after removing the expiration.
            System.out.println("TTL: " + client.ttl("username"));

            // Delete the key from the store.
            System.out.println("DELETE: " + client.delete("username"));

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}