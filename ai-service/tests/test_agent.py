import httpx
import pytest
from fastapi.testclient import TestClient

from app import agent
from app.main import app

client = TestClient(app)
HEADERS = {
    "Authorization": "Bearer test-integration-token",
    "X-User-Authorization": "Bearer verified-user-jwt",
}


@pytest.fixture(autouse=True)
def integration_secret(monkeypatch):
    monkeypatch.setattr(agent, "AI_INTEGRATION_TOKEN", "test-integration-token")


def test_registration_faq_uses_local_fallback():
    response = client.post("/api/agent/chat", headers=HEADERS,
                           json={"message": "How can I register as a patient?", "conversation_id": "faq-1"})
    assert response.status_code == 200
    assert response.json()["tool_used"] == "hospital_faq"
    assert "registration option" in response.json()["answer"]
    assert response.json()["mode"] == "fallback"


def test_doctor_search_uses_backend_data(monkeypatch):
    async def plan(_message):
        return "search_doctors", {"keyword": "cardiology"}, "fallback"

    async def backend(_client, path, user_auth, **params):
        assert path == "/api/v1/doctors/search"
        assert user_auth == "Bearer verified-user-jwt"
        assert params == {"keyword": "cardiology"}
        return [{"firstName": "Asha", "lastName": "Rao", "specialization": "Cardiology"}]

    monkeypatch.setattr(agent, "choose_tool", plan)
    monkeypatch.setattr(agent, "call_backend", backend)
    response = client.post("/api/agent/chat", headers=HEADERS, json={"message": "Find a cardiologist"})
    assert response.status_code == 200
    assert response.json()["tool_used"] == "search_doctors"
    assert "Asha Rao" in response.json()["answer"]


def test_availability_uses_backend_and_validated_window(monkeypatch):
    async def plan(_message):
        return "check_doctor_availability", {
            "start_time": "2099-05-01T10:00:00", "end_time": "2099-05-01T10:30:00"
        }, "fallback"

    async def backend(_client, path, user_auth, **params):
        assert path == "/api/v1/doctors/available"
        assert user_auth == "Bearer verified-user-jwt"
        assert params["startTime"].startswith("2099-05-01T10:00:00")
        return [{"firstName": "Asha", "lastName": "Rao", "specialization": "Cardiology"}]

    monkeypatch.setattr(agent, "choose_tool", plan)
    monkeypatch.setattr(agent, "call_backend", backend)
    response = client.post("/api/agent/chat", headers=HEADERS, json={"message": "Check availability"})
    assert response.status_code == 200
    assert response.json()["tool_used"] == "check_doctor_availability"
    assert "Asha Rao" in response.json()["answer"]


def test_unauthorized_request_is_rejected():
    response = client.post("/api/agent/chat", json={"message": "Find a doctor"})
    assert response.status_code == 401


def test_appointments_always_use_current_patient_endpoint(monkeypatch):
    async def plan(_message):
        return "get_patient_appointments", {}, "fallback"

    async def backend(_client, path, user_auth, **params):
        assert path == "/api/v1/appointments/mine"
        assert user_auth == "Bearer verified-user-jwt"
        assert params == {}
        return [{"id": 13, "doctorName": "Asha Rao", "appointmentDatetime": "2099-05-01T10:00:00", "status": "BOOKED"}]

    monkeypatch.setattr(agent, "choose_tool", plan)
    monkeypatch.setattr(agent, "call_backend", backend)
    response = client.post("/api/agent/chat", headers=HEADERS,
                           json={"message": "Show my appointments", "patient_id": 999})
    assert response.status_code == 200
    assert "#13" in response.json()["answer"]


def test_invalid_tool_arguments_do_not_call_backend(monkeypatch):
    async def plan(_message):
        return "check_doctor_availability", {
            "start_time": "2099-05-01T10:30:00", "end_time": "2099-05-01T10:00:00"
        }, "llm"

    async def backend(*_args, **_kwargs):
        pytest.fail("Invalid arguments must not call the hospital API")

    monkeypatch.setattr(agent, "choose_tool", plan)
    monkeypatch.setattr(agent, "call_backend", backend)
    response = client.post("/api/agent/chat", headers=HEADERS, json={"message": "Check availability"})
    assert response.status_code == 200
    assert response.json()["status"] == "invalid_arguments"


def test_backend_denies_patient_data_for_wrong_session(monkeypatch):
    async def plan(_message):
        return "get_patient_appointments", {}, "fallback"

    async def backend(*_args, **_kwargs):
        raise agent.HTTPException(status_code=403, detail="Not authorized")

    monkeypatch.setattr(agent, "choose_tool", plan)
    monkeypatch.setattr(agent, "call_backend", backend)
    response = client.post("/api/agent/chat", headers=HEADERS, json={"message": "Show my appointments"})
    assert response.status_code == 403


@pytest.mark.parametrize("message", ["Book an appointment", "Reschedule my appointment", "Cancel my appointment"])
def test_changes_always_require_confirmation_and_do_not_mutate(message):
    response = client.post("/api/agent/chat", headers=HEADERS, json={"message": message})
    assert response.status_code == 200
    assert response.json()["requires_confirmation"] is True
    assert response.json()["status"] == "confirmation_required"
    assert response.json()["tool_used"] is None


def test_confirmation_continues_with_guidance_without_writing_data():
    response = client.post("/api/agent/chat", headers=HEADERS,
                           json={"message": "CONFIRMED_APPOINTMENT_GUIDANCE"})
    assert response.status_code == 200
    assert response.json()["requires_confirmation"] is False
    assert "No appointment has been created or changed" in response.json()["answer"]


def test_provider_unavailable_falls_back_to_local_matching(monkeypatch):
    class UnavailableProvider:
        async def __aenter__(self):
            return self

        async def __aexit__(self, *_args):
            return None

        async def post(self, *_args, **_kwargs):
            raise httpx.ConnectError("offline")

    monkeypatch.setattr(agent, "AI_GATEWAY_API_KEY", "configured-for-this-test")
    monkeypatch.setattr(agent.httpx, "AsyncClient", UnavailableProvider)
    response = client.post("/api/agent/chat", headers=HEADERS, json={"message": "How do I register?"})
    assert response.status_code == 200
    assert response.json()["mode"] == "fallback"
    assert response.json()["tool_used"] == "hospital_faq"
