"""The single, read-only hospital assistant and its allow-listed backend tools."""

import json
import os
import re
from datetime import datetime, timedelta
from typing import Any

import httpx
from fastapi import APIRouter, Header, HTTPException
from pydantic import BaseModel, ConfigDict, Field, ValidationError, field_validator, model_validator

router = APIRouter(prefix="/api/agent", tags=["Hospital assistant"])
BACKEND_API_URL = os.getenv("BACKEND_API_URL", "http://localhost:8080").rstrip("/")
AI_GATEWAY_API_KEY = os.getenv("AI_GATEWAY_API_KEY", "")
AI_GATEWAY_BASE_URL = os.getenv("AI_GATEWAY_BASE_URL", "https://ai-gateway.vercel.sh/v1").rstrip("/")
AI_GATEWAY_MODEL = os.getenv("AI_GATEWAY_MODEL", "openai/gpt-4o-mini")
AI_INTEGRATION_TOKEN = os.getenv("AI_INTEGRATION_TOKEN", "")


class ChatRequest(BaseModel):
    message: str = Field(min_length=1, max_length=2000)
    conversation_id: str | None = Field(default=None, max_length=100)

    @field_validator("message")
    @classmethod
    def clean_message(cls, value: str) -> str:
        value = value.strip()
        if not value or any(ord(ch) in range(0x200B, 0x2010) or ord(ch) in (0x202A, 0x202B, 0x202D, 0x202E) for ch in value):
            raise ValueError("Message is empty or contains unsupported control characters")
        return value


class SearchDoctorsArgs(BaseModel):
    model_config = ConfigDict(extra="forbid")
    keyword: str = Field(default="", max_length=100)


class AvailabilityArgs(BaseModel):
    model_config = ConfigDict(extra="forbid")
    start_time: datetime
    end_time: datetime

    @model_validator(mode="after")
    def valid_window(self):
        if self.end_time <= self.start_time or self.end_time.date() != self.start_time.date() or (self.end_time - self.start_time).total_seconds() > 7200:
            raise ValueError("Availability window must be positive and no longer than two hours")
        if self.start_time < datetime.now(tz=self.start_time.tzinfo):
            raise ValueError("Availability must be checked for a future time")
        return self


class EmptyArgs(BaseModel):
    model_config = ConfigDict(extra="forbid")


TOOL_SCHEMAS = {
    "search_doctors": SearchDoctorsArgs,
    "check_doctor_availability": AvailabilityArgs,
    "get_patient_appointments": EmptyArgs,
    "hospital_faq": EmptyArgs,
}


def local_plan(message: str) -> tuple[str, dict[str, Any]] | None:
    text = message.lower()
    if re.search(r"\b(diagnos|prescri|medicine|medication|what should i take|symptoms)\b", text):
        return "medical_advice", {}
    if re.search(r"\b(cancel|reschedul|change|move|book|schedule|make an appointment)\b", text):
        return "appointment_change", {}
    if re.search(r"\b(my (?:upcoming |next |past )?appointments?|my bookings?|appointment history|when is my appointment)\b", text):
        return "get_patient_appointments", {}
    if re.search(r"\b(available|availability|free slot|open slot)\b", text):
        match = re.search(r"\b(\d{4}-\d{2}-\d{2})[ t](\d{1,2}:\d{2})\b", text)
        if not match:
            return "clarify_availability", {}
        try:
            start = datetime.fromisoformat(f"{match.group(1)}T{match.group(2)}")
        except ValueError:
            return "invalid_arguments", {}
        return "check_doctor_availability", {"start_time": start.isoformat(), "end_time": (start + timedelta(minutes=30)).isoformat()}
    if re.search(r"\b(doctor|doctors|specialist|specialization|specialisation|cardiolog|dentist|dermatolog|pediatric|orthop|neurolog|gynecolog|ophthalmolog)\w*\b", text):
        keyword = ""
        match = re.search(r"\b(cardiolog\w*|dentist\w*|dermatolog\w*|pediatric\w*|orthop\w*|neurolog\w*|gynecolog\w*|ophthalmolog\w*)\b", text)
        if match:
            keyword = match.group(0)
        else:
            name = re.search(r"\b(?:doctor|dr\.?|with|named)\s+([a-z][a-z'-]+(?:\s+[a-z][a-z'-]+)?)", text)
            if name:
                keyword = name.group(1)
        return "search_doctors", {"keyword": keyword}
    if re.search(r"\b(register|registration|sign up|new patient|book|appointment|hours|opening|location|address|contact|phone|insurance|faq|hospital)\b", text):
        return "hospital_faq", {}
    return None


async def choose_tool(message: str) -> tuple[str, dict[str, Any], str]:
    if AI_GATEWAY_API_KEY:
        try:
            async with httpx.AsyncClient(timeout=8) as client:
                response = await client.post(
                    f"{AI_GATEWAY_BASE_URL}/chat/completions",
                    headers={"Authorization": f"Bearer {AI_GATEWAY_API_KEY}"},
                    json={
                        "model": AI_GATEWAY_MODEL,
                        "temperature": 0,
                        "max_tokens": 180,
                        "response_format": {"type": "json_object"},
                        "messages": [
                            {"role": "system", "content": "Classify a hospital admin query. Return only JSON {tool,arguments}. Allowed tools: search_doctors {keyword:string}; check_doctor_availability {start_time: ISO datetime,end_time: ISO datetime}; get_patient_appointments {}; hospital_faq {}. Never return patient IDs. For booking, rescheduling, or cancellation return appointment_change. For medical diagnosis or treatment return medical_advice. Never answer the question."},
                            {"role": "user", "content": message},
                        ],
                    },
                )
                response.raise_for_status()
                content = response.json()["choices"][0]["message"]["content"]
                plan = json.loads(content)
                return str(plan["tool"]), plan.get("arguments", {}), "llm"
        except (httpx.HTTPError, KeyError, ValueError, TypeError, json.JSONDecodeError):
            pass
    fallback = local_plan(message)
    if fallback:
        return fallback[0], fallback[1], "fallback"
    return "unknown", {}, "fallback"


def faq_answer(message: str) -> str:
    text = message.lower()
    if re.search(r"\b(register|registration|sign up|new patient)\b", text):
        return "Open the Register link on the sign-in page and complete the form. New self-service registrations are created as patient accounts. If you need help, contact hospital reception."
    if re.search(r"\b(book|appointment|schedule)\b", text):
        return "You can search for a doctor and check an available time with me. To book an appointment, use the hospital's appointment workflow or contact reception; I won't create or change a booking here."
    if re.search(r"\b(hour|open|close|location|address|contact|phone|insurance)\b", text):
        return "I don't have verified hospital hours, location, phone, or insurance details in the connected hospital data. Please contact hospital reception for current information."
    return "I can help find doctors, check appointment availability, show your own appointments, and explain registration or booking steps. Hospital-specific contact details aren't configured here."


async def call_backend(client: httpx.AsyncClient, path: str, user_authorization: str, **params) -> Any:
    try:
        response = await client.get(
            f"{BACKEND_API_URL}{path}",
            params=params,
            headers={"Authorization": user_authorization},
        )
        if response.status_code in (401, 403):
            raise HTTPException(status_code=response.status_code, detail="Your account is not authorized to access this information")
        response.raise_for_status()
        data = response.json()
        return data.get("data", data)
    except httpx.HTTPStatusError as exc:
        raise HTTPException(status_code=502, detail="The hospital data service could not complete this request") from exc
    except httpx.RequestError as exc:
        raise HTTPException(status_code=503, detail="The hospital data service is unavailable") from exc


def doctor_answer(doctors: list[dict[str, Any]]) -> str:
    if not doctors:
        return "No matching doctors were found in the current hospital directory."
    names = []
    for doctor in doctors[:10]:
        name = " ".join(filter(None, [doctor.get("firstName"), doctor.get("lastName")])) or "Doctor"
        details = ", ".join(filter(None, [doctor.get("specialization"), doctor.get("departmentName")]))
        names.append(f"{name}" + (f" — {details}" if details else ""))
    return "Doctors in the hospital directory: " + "; ".join(names) + "."


@router.post("/chat")
async def chat(request: ChatRequest, authorization: str | None = Header(None), x_user_authorization: str | None = Header(None)):
    if not AI_INTEGRATION_TOKEN or authorization != f"Bearer {AI_INTEGRATION_TOKEN}":
        raise HTTPException(status_code=401, detail="Unauthorized")
    if not x_user_authorization or not x_user_authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="A verified user session is required")

    if request.message == "CONFIRMED_APPOINTMENT_GUIDANCE":
        return {"answer": "Thanks for confirming. No appointment has been created or changed in this chat. Please use the appointment section of your dashboard or contact reception to complete the booking change.",
                "tool_used": None, "requires_confirmation": False, "status": "ok", "mode": "fallback",
                "conversation_id": request.conversation_id}

    tool, raw_args, mode = await choose_tool(request.message)
    status = "ok"
    answer = ""
    tool_used = None
    if tool == "medical_advice":
        answer = "I can't provide a diagnosis or recommend medicine. Please speak with a licensed healthcare professional. If this is urgent, tell a trusted adult and contact local emergency services."
    elif tool == "appointment_change":
        answer = "Please confirm that you want to continue to the hospital's appointment workflow. I won't create, reschedule, or cancel an appointment from this chat."
        status = "confirmation_required"
    elif tool == "clarify_availability":
        answer = "What date and start time should I check? Please use YYYY-MM-DD HH:MM so I can check the hospital's schedule."
    elif tool == "invalid_arguments":
        answer = "That date or time isn't valid. Please send a future date and time in YYYY-MM-DD HH:MM format."
        status = "invalid_arguments"
    elif tool == "unknown":
        answer = "I can help with doctor search, appointment availability, your appointments, registration, and booking guidance. What would you like to know?"
    elif tool == "hospital_faq":
        answer = faq_answer(request.message)
        tool_used = "hospital_faq"
    else:
        schema = TOOL_SCHEMAS.get(tool)
        if schema is None:
            status, answer = "error", "I couldn't safely handle that request. Please rephrase it."
        else:
            try:
                args = schema.model_validate(raw_args)
            except ValidationError:
                status, answer = "invalid_arguments", "I need a valid doctor search or time window before I can check the hospital records."
            else:
                async with httpx.AsyncClient(timeout=10) as client:
                    if tool == "search_doctors":
                        doctors = await call_backend(client, "/api/v1/doctors/search", x_user_authorization, keyword=args.keyword)
                        answer, tool_used = doctor_answer(doctors or []), tool
                    elif tool == "check_doctor_availability":
                        doctors = await call_backend(client, "/api/v1/doctors/available", x_user_authorization,
                                                     startTime=args.start_time.isoformat(), endTime=args.end_time.isoformat())
                        answer, tool_used = doctor_answer(doctors or []), tool
                    elif tool == "get_patient_appointments":
                        appointments = await call_backend(client, "/api/v1/appointments/mine", x_user_authorization)
                        if not appointments:
                            answer = "No appointments were found for your account."
                        else:
                            answer = "Your appointments: " + "; ".join(
                                f"#{a.get('id')}: {a.get('doctorName') or 'Doctor'}, {a.get('appointmentDatetime')}, {a.get('status')}"
                                for a in appointments[:20]
                            ) + "."
                        tool_used = tool

    return {"answer": answer, "tool_used": tool_used, "requires_confirmation": status == "confirmation_required", "status": status,
            "mode": mode, "conversation_id": request.conversation_id}
