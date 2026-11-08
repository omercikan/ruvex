"""
Basic usage example for the Ruvex Python SDK.

Requires a running Ruvex server (default: localhost:6379).
"""

from ruvex import RuvexClient, RuvexCommandError, RuvexConnectionError


def main():
    print("Connecting to Ruvex server...")

    try:
        with RuvexClient(host="localhost", port=6379) as client:
            print("\n1. Health Check:")
            pong = client.ping()
            print(f"PING -> {pong}")

            print("\n2. Basic String Storage:")
            client.set("user:1001", "Ömer")
            print("SET user:1001 -> OK")

            val = client.get("user:1001")
            print(f"GET user:1001 -> {val}")

            exists = client.exists("user:1001")
            print(f"EXISTS user:1001 -> {exists}")

            print("\n3. Expiration and TTL:")
            client.expire("user:1001", 60)
            print("EXPIRE user:1001 (60s) -> OK")

            ttl = client.ttl("user:1001")
            print(f"TTL user:1001 -> {ttl} seconds remaining")

            client.persist("user:1001")
            print("PERSIST user:1001 -> Expiration removed")

            ttl_after = client.ttl("user:1001")
            print(f"TTL user:1001 after PERSIST -> {ttl_after} (-1 means no expiration)")

            print("\n4. Database Statistics:")
            count = client.dbsize()
            print(f"DBSIZE -> {count} keys stored")

            print("\n5. Deletion:")
            deleted = client.delete("user:1001")
            print(f"DEL user:1001 -> {deleted}")

            val_after = client.get("user:1001")
            print(f"GET user:1001 -> {val_after} (None)")

            print("\n6. Error Handling Example:")
            try:
                client.get("")  # Empty key
            except RuvexCommandError as e:
                print(f"Caught expected error: {e}")

    except RuvexConnectionError as e:
        print(f"Could not connect to Ruvex server: {e}")
        print("Please ensure the Ruvex server is running on localhost:6379.")


if __name__ == "__main__":
    main()
