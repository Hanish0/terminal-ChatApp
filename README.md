Simple Java terminal chat server
=========================================

A small learning chat server and client written in plain Java sockets.

What it includes
- `Server.java` — server that accepts multiple clients, supports authentication, broadcast, private messages, and commands.
- `Client.java` — simple terminal client that connects to the server.
- `AuthManager.java` — username/password handling using SHA-256 hashed passwords stored in `USERS.txt`.
- `ServerLogger.java` / `server.log` — thread-safe logging of server events (connections, messages, PMs, disconnects).

Quick start (Linux)
1. Compile:

```bash
javac *.java
```

2. Start the server (runs on port 8080 by default):

```bash
java Server
```

3. Start a client (run in another terminal):

```bash
java Client
```

Default credentials & registration
- If `USERS.txt` is empty, clients can choose `1` to register with a username and password.
- Passwords are stored as SHA-256 hashes in `USERS.txt`.

Basic commands (type from the client):
- `/quit` — disconnect from server
- `/users` — list online users (#id and username)
- `/pm #<id> <message>` — private message to a client by id
- `/help` — show available commands

Logging
- Server events are appended to `server.log` with timestamps. Example entries:
  - `[2025-10-24 12:34:56] User 'alice' connected from /192.168.1.10:52344`
  - `[2025-10-24 12:35:00] alice -> ALL: Hello world`
  - `[2025-10-24 12:35:05] alice -> bob (PM): Hey`
  - `[2025-10-24 12:36:00] User 'alice' disconnected`

Next steps / TODOs

[ ] Refactor command parsing
[ ] Improve client UX (add echo)


Notes
- The project is intentionally minimal and synchronous in places to make learning socket programming straightforward.
- For production use, consider TLS, stronger password storage (bcrypt/argon2), and better error handling.

Enjoy experimenting — ask if you want me to apply the command-dispatch refactor or improve the client prompts step-by-step.
