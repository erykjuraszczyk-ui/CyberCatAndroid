# Cyber Cat — Assistant AI Brain v0.7

## What's new

- Provider interface separates chat orchestration from the model implementation.
- Optional OpenAI-compatible local model client at /v1/chat/completions.
- Compatible server examples: llama.cpp server and Ollama OpenAI-compatible API.
- Settings for endpoint and model name are stored locally in app-private SharedPreferences.
- AI provider is disabled by default; offline command handling remains available.
- Known Android and Tamagotchi commands are handled locally before a model request.
- Unknown conversational messages are sent only after the user explicitly enables the local provider.
- The model receives the current message plus a short system context built from Tamagotchi stats and personality traits.
- The app does not send previous conversation turns, voice recordings, account data, contacts or location.
- Model output is display-only; it cannot trigger Android intents or Tamagotchi actions.
- HTTP endpoints are limited to private IPv4 ranges (10/8, 172.16/12, 192.168/16) and loopback. DNS names and public IPs are rejected.
- Redirects are disabled, request timeouts are bounded, and response size is capped at 256 KB.

## Setup

1. Run a local model server on a computer connected to the same trusted Wi-Fi/LAN as the REDMAGIC 7.
2. Enable its OpenAI-compatible Chat Completions endpoint.
3. In Cyber Cat, enter an address such as http://192.168.1.20:8080/v1/chat/completions and the model identifier configured on the server.
4. Tap "Zapisz i włącz lokalny AI".
5. To return to offline-only operation, tap "Wyłącz lokalny AI (tryb offline)".

The IP address above is only an example. Use the actual private IPv4 address and port of your model server. The server firewall must permit connections from the phone on the selected port.

The app intentionally does not support cloud endpoints or API keys in this milestone. It does not silently discover servers. Use only a model server and network you trust.

## Privacy and permissions

- INTERNET is added for the optional local model connection.
- Cleartext HTTP is enabled at the Android application layer because many local inference servers expose HTTP. The app-level endpoint validator permits requests only to literal private IPv4 or loopback addresses and the fixed /v1/chat/completions path.
- No request is made unless the local provider is explicitly enabled and the incoming message is not a locally recognized command.
- Chat remains session-only. The provider sends only the current message and generated gameplay context.
- Offline mode is the default and does not send chat text over the network.

## Technical limits

- This is a client for a user-hosted model server, not an LLM running inside the APK.
- Model memory use and inference happen on the host computer/server.
- Network availability, server configuration, model format and latency depend on the selected host.
- The debug APK still requires physical REDMAGIC 7 validation.
