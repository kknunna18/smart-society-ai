# Smart Society AI Realtime Voice Assistant

The browser connects to the OpenAI Realtime API over WebRTC using a short-lived client secret minted by the authenticated Spring Boot API. The permanent API key remains server-side.

## Development configuration

Use the lower-cost Realtime mini model while developing:

```properties
OPENAI_API_KEY=your-server-side-api-key
OPENAI_REALTIME_MODEL=gpt-realtime-2.1-mini
OPENAI_REALTIME_VOICE=marin
```

The backend defaults to `gpt-realtime-2.1-mini` and `marin` when the optional model and voice variables are not set. Set `OPENAI_REALTIME_MODEL=gpt-realtime-2.1` only when intentionally testing the higher-cost model.

## Endpoints

- `POST /api/ai/voice/session` — authenticated request with `societyId`; verifies society access and returns a short-lived client secret.
- `POST /api/ai/voice/tool` — authenticated request with `societyId`, `conversationId`, and `question`; verifies scope and routes the utterance through the existing Spring AI/MCP agent.

The voice model is instructed to detect the administrator's language and respond in that language, allowing language switching. Existing assistant tools and business validations remain authoritative. Write operations must still receive explicit confirmation.

## Cost controls

- End the voice session when idle; do not leave microphone sessions running.
- Keep spoken answers concise and avoid reading long records aloud.
- Use short test conversations and monitor usage in the OpenAI API usage dashboard.
- Remember that calls delegated to the existing Spring AI assistant may incur additional model and embedding costs.

## Security

Do not expose or log the permanent API key or ephemeral client secret. The backend derives the OpenAI safety identifier from the authenticated user ID. Society scope is revalidated on both endpoints.
