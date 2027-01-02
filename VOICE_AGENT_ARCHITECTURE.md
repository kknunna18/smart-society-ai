# Conversational voice agent architecture

## Responsibilities

- Angular owns microphone permission, WebRTC lifecycle, transcript presentation and user-visible voice state.
- OpenAI Realtime owns speech-to-speech interaction and selects the single authenticated backend function.
- Spring Boot owns user identity, society scope, language policy, workflow orchestration, confirmation checks and persistence.
- MCP exposes validated business capabilities and never receives browser audio or the OpenAI server API key.

## Request path

1. Angular requests a short-lived Realtime client secret from `POST /api/ai/voice/session`.
2. Spring Boot validates the authenticated user's access to the selected society and applies the explicit language policy.
3. Realtime calls `ask_smart_society_assistant` through the authenticated `POST /api/ai/voice/tool` bridge.
4. `VoiceAgentOrchestrator` revalidates society access, establishes the conversation identifier, delegates to the existing AI/MCP business capability layer and records the exchange.
5. Write operations continue to use persisted drafts and backend confirmation endpoints. The model's spoken acknowledgement is not an authorization decision.

## Language policy

Supported starting languages: English, Telugu, Hindi, Tamil and Kannada, plus auto-detect. A selected language remains active until the administrator explicitly asks to switch. Names, apartment identifiers, emails, phone numbers and amounts must be preserved.

## Workflow evolution

The resident-registration draft/confirm endpoints remain the reference workflow. The next workflow iteration should formalize the existing persisted draft lifecycle as COLLECTING_DETAILS, VALIDATING, DRAFT_READY, AWAITING_CONFIRMATION, COMPLETED, CANCELLED, EXPIRED and FAILED, without introducing a second resident creation path.

## Operational telemetry

The orchestrator logs request duration, society scope and conversation correlation ID. Do not log bearer tokens, audio payloads, client secrets or sensitive resident fields.

## Important implementation boundary

This increment introduces an orchestration boundary around the existing Spring AI/MCP business layer. It does not yet eliminate the second LLM reasoning pass: the current AIService remains the fallback for existing natural-language business tools. A later change can route stable typed voice intents directly to deterministic workflow services after those service contracts and confirmation cards are implemented and integration-tested.
