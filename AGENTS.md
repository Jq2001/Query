# Prototype Instructions

Run the local server yourself and open the preview in the in-app browser. Do not give the user server-start instructions when you can run it.

Before making substantial visual changes, use the Product Design plugin's `get-context` skill when the visual source is unclear or no longer matches the current goal. When the user gives durable prototype-specific design feedback, preferences, or decisions, record them in `AGENTS.md`.

When implementing from a selected generated mock, treat that image as the source of truth for layout, component anatomy, density, spacing, color, typography, visible content, and hierarchy.

## Confirmed product decisions

- Primary chat visual target: `docs/design/chat-assistant-concept-desktop.png`. The legacy advanced-query workspace keeps its existing visual behavior.
- The user enters a human-readable business number or name. The application stores the Kingdee internal FID only after a suggestion is selected.
- The primary product experience is a GPT-style conversational material-data assistant: users ask questions in natural language and the assistant presents the requested Kingdee material data directly in the conversation. Natural-language results must not be written into the existing material entry table.
- The conversational experience targets desktop web browsers only; mobile layouts and native clients are out of scope.
- Runtime Qwen configuration may be changed from the page only when the HTTP client is on the backend server's loopback address. Overrides remain in backend memory, never return the API key, and reset on restart.
- Each row supports fuzzy autocomplete plus an independent query action; the page also supports one-click batch query.
- A single query accepts at most 200 material rows. Batch paste accepts Excel columns and common text separators.
- Batch confirmation treats unselected input as an exact material code and sends one deduplicated detail request; it must not issue one autocomplete request per row.
- Autocomplete shows only the material code and name. Kingdee FID remains internal state and is not displayed to users.
- Backend compatibility target: Java 8 and Spring Boot 2.7.x.
- Kingdee access must use the SDK already present in the parent workspace.
