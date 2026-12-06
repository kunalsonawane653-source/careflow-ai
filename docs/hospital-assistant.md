# MediCare Hospital Assistant

## Architecture

The dashboard chat sends `message` and `conversationId` to the authenticated Spring endpoint `POST /api/v1/agent/chat`. Spring validates the user's JWT, then calls the FastAPI agent with a separate server-side integration token and forwards the already-validated user token for data access. The browser cannot supply a patient ID or the service token.

FastAPI selects one allow-listed read tool. It uses the configured OpenAI-compatible gateway only to classify intent and tool arguments. Tool inputs are validated before use. Without a gateway key, or when the provider is unavailable, deterministic local intent matching is used and labeled in the chat as **Local intent matching · not generative AI**.

## Tools

- `search_doctors`: searches active doctors by name or specialization through the authenticated hospital API.
- `check_doctor_availability`: checks the requested future time against the doctor's configured schedule and existing booked appointments.
- `get_patient_appointments`: uses the authenticated user's patient profile and returns only that patient's appointment list.
- `hospital_faq`: answers registration and booking guidance from fixed text. It does not make up hours, address, phone, or insurance information.

Appointment creation, rescheduling, and cancellation are not exposed as agent tools. The chat asks the user to confirm before handing off to the existing appointment workflow; confirming never writes an appointment record.

The assistant does not diagnose conditions or recommend medicines. It only reports records returned by the hospital API and does not invent doctors, open slots, or appointments.

## Setup

The assistant does not require an AI provider key. Set `AI_INTEGRATION_TOKEN` to the same private value for Spring and FastAPI, and run the existing backend and AI service. Public self-service signups are patient-only and create a patient profile. In Docker Compose the service-to-service URLs are configured for the Compose network. `AI_GATEWAY_API_KEY` is optional; `AI_GATEWAY_BASE_URL` and `AI_GATEWAY_MODEL` select an OpenAI-compatible provider when configured.

Install AI-service development requirements with `python -m pip install -r ai-service/requirements-dev.txt`, then run `python -m pytest -q` from `ai-service`. Run the dashboard with `npm run dev` from `frontend`.

## Limitations

The local fallback uses keyword and date matching and may ask for clarification when it cannot identify a precise date/time. The FAQ only contains verified workflow guidance, not operational contact details. Booking changes must be completed through the existing hospital workflow after the user confirms they want to continue.
