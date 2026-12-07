"""CareFlow AI Service - FastAPI endpoints for AI-powered healthcare analytics"""

import os
import logging
import httpx
from fastapi import FastAPI, HTTPException, Depends, Header, Request, Query
from fastapi.responses import JSONResponse
from pydantic import BaseModel, Field
from typing import Optional, List
import numpy as np
from datetime import datetime, timedelta
from contextlib import asynccontextmanager

# Configure structured logging
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s - %(name)s - %(levelname)s - %(message)s"
)
logger = logging.getLogger("careflow-ai-service")

# Configuration
AI_GATEWAY_API_KEY = os.getenv("AI_GATEWAY_API_KEY", "")
AI_GATEWAY_BASE_URL = os.getenv("AI_GATEWAY_BASE_URL", "https://ai-gateway.vercel.sh/v1")
AI_GATEWAY_MODEL = os.getenv("AI_GATEWAY_MODEL", "openai/gpt-4o-mini")

# Integration token MUST be set via AI_INTEGRATION_TOKEN env var - no default
AI_INTEGRATION_TOKEN = os.getenv("AI_INTEGRATION_TOKEN", "")

# Global HTTP client with connection pooling
http_client: httpx.AsyncClient = None


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Application lifespan - startup and shutdown events"""
    global http_client
    # Startup: Initialize HTTP client with connection pooling
    limits = httpx.Limits(max_keepalive_connections=20, max_connections=100)
    timeout = httpx.Timeout(30.0, connect=10.0)
    http_client = httpx.AsyncClient(
        limits=limits,
        timeout=timeout,
        headers={"User-Agent": "careflow-ai-service/1.0"}
    )
    logger.info("HTTP client initialized with connection pooling")
    yield
    # Shutdown: Close HTTP client
    await http_client.aclose()
    logger.info("HTTP client closed")


app = FastAPI(
    title="CareFlow AI Service",
    version="1.0.0",
    description="AI-powered healthcare analytics service",
    lifespan=lifespan,
    docs_url="/docs",
    redoc_url="/redoc",
)

from app.agent import router as agent_router
app.include_router(agent_router)


# Models
class AppointmentData(BaseModel):
    """Appointment data for prediction"""
    lead_time_days: int
    day_of_week: int
    appointment_type: str
    previous_cancellations: int = 0
    historical_attendance_rate: float = 0.8


class NoShowPrediction(BaseModel):
    """No-show prediction result"""
    probability: float
    risk_category: str
    recommendation: str


class DemandForecast(BaseModel):
    """Demand forecast result"""
    date: str
    predicted_appointments: int
    confidence_low: int
    confidence_high: int


class AIRequest(BaseModel):
    """Request to AI Gateway"""
    model: str = Field(default=AI_GATEWAY_MODEL)
    messages: list
    max_tokens: int = 500
    temperature: float = 0.7


class HealthResponse(BaseModel):
    """Health check response"""
    status: str
    service: str


class WorkloadMetrics(BaseModel):
    """Doctor workload metrics"""
    total_doctors: int
    average_daily_appointments: int
    peak_hours: list[str]
    underbooked_doctors: int
    overbooked_doctors: int


class WorkloadResponse(BaseModel):
    """Workload analytics response"""
    metrics: WorkloadMetrics
    recommendations: list[str]


class ModelsResponse(BaseModel):
    """AI models response"""
    configured: bool
    message: str = None
    error: str = None
    available_models: list[str]


# Rate limiting - simple in-memory store (use Redis in production)
class RateLimiter:
    def __init__(self, requests_per_minute: int = 60):
        self.requests_per_minute = requests_per_minute
        self.requests = {}

    async def check_rate_limit(self, key: str) -> bool:
        import time
        now = time.time()
        if key not in self.requests:
            self.requests[key] = []
        # Remove old entries
        self.requests[key] = [t for t in self.requests[key] if now - t < 60]
        if len(self.requests[key]) >= self.requests_per_minute:
            return False
        self.requests[key].append(now)
        return True


rate_limiter = RateLimiter(requests_per_minute=60)


# Security dependency
async def verify_integration_token(authorization: Optional[str] = Header(None)):
    """Verify integration token for Spring Boot backend"""
    if not AI_INTEGRATION_TOKEN:
        raise HTTPException(status_code=503, detail="AI integration token is not configured")
    if authorization != f"Bearer {AI_INTEGRATION_TOKEN}":
        logger.warning("Invalid integration token attempted")
        raise HTTPException(status_code=401, detail="Invalid integration token")
    return True


async def rate_limit_dependency(request: Request):
    """Rate limiting dependency"""
    client_ip = request.client.host if request.client else "unknown"
    if not await rate_limiter.check_rate_limit(client_ip):
        logger.warning(f"Rate limit exceeded for IP: {client_ip}")
        raise HTTPException(status_code=429, detail="Rate limit exceeded")
    return True


# Health check endpoint
@app.get("/health", response_model=HealthResponse, tags=["Health"])
async def health_check():
    """Health check endpoint"""
    return HealthResponse(status="healthy", service="careflow-ai-service")


# AI Feature 1: Appointment No-Show Prediction
@app.post(
    "/predict/no-show",
    response_model=NoShowPrediction,
    dependencies=[Depends(verify_integration_token), Depends(rate_limit_dependency)],
    tags=["AI Predictions"]
)
async def predict_no_show(appointment: AppointmentData):
    """
    Predict appointment no-show probability
    AI Feature 1: Appointment No-Show Prediction
    """
    logger.info(f"Predicting no-show for appointment: {appointment}")

    # Simplified prediction model (in production, use trained ML model)
    base_probability = 0.15

    # Lead time effect (longer lead = higher no-show risk)
    lead_factor = min(appointment.lead_time_days / 30, 0.5)

    # Weekend effect
    weekend_factor = 0.1 if appointment.day_of_week in [5, 6] else 0

    # Previous cancellations effect
    cancellation_factor = min(appointment.previous_cancellations * 0.05, 0.25)

    probability = base_probability + lead_factor + weekend_factor + cancellation_factor
    probability = min(probability, 0.95)

    # Determine risk category
    if probability < 0.3:
        risk_category = "LOW"
        recommendation = "Standard reminder sufficient"
    elif probability < 0.6:
        risk_category = "MEDIUM"
        recommendation = "Send SMS reminder 24 hours before"
    else:
        risk_category = "HIGH"
        recommendation = "Send SMS + call reminder 48 hours before"

    prediction = NoShowPrediction(
        probability=round(probability, 4),
        risk_category=risk_category,
        recommendation=recommendation
    )

    logger.info(f"Prediction result: {prediction}")
    return prediction


# AI Feature 2: Appointment Demand Forecasting
@app.post(
    "/forecast/demand",
    response_model=List[DemandForecast],
    dependencies=[Depends(verify_integration_token), Depends(rate_limit_dependency)],
    tags=["AI Predictions"]
)
async def forecast_demand(
    days_ahead: int = Query(default=7, ge=1, le=30)
):
    """
    Forecast appointment demand
    AI Feature 2: Appointment Demand Forecasting
    """
    logger.info(f"Forecasting demand for {days_ahead} days ahead")

    forecasts = []
    today = datetime.now()

    for i in range(min(days_ahead, 30)):
        date = today + timedelta(days=i)
        base_demand = 15 + np.sin(i * 0.5) * 5  # Weekly seasonality
        variance = np.random.normal(0, 3)  # Random variation

        predicted = max(5, int(base_demand + variance))

        forecasts.append(DemandForecast(
            date=date.strftime("%Y-%m-%d"),
            predicted_appointments=predicted,
            confidence_low=max(3, predicted - 4),
            confidence_high=predicted + 4
        ))

    logger.info(f"Generated {len(forecasts)} forecasts")
    return forecasts


# AI Feature 3: Administrative AI Assistant
@app.post(
    "/ai/query",
    response_model=dict,
    dependencies=[Depends(verify_integration_token), Depends(rate_limit_dependency)],
    tags=["AI Assistant"]
)
async def query_ai_gateway(request: AIRequest):
    """
    Query Vercel AI Gateway for administrative assistance
    AI Feature 3: Administrative AI Assistant
    """
    logger.info(f"Querying AI Gateway with model: {request.model}")

    if not AI_GATEWAY_API_KEY:
        logger.error("AI Gateway not configured - missing API key")
        raise HTTPException(
            status_code=503,
            detail="AI Gateway not configured. Set AI_GATEWAY_API_KEY environment variable."
        )

    try:
        response = await http_client.post(
            f"{AI_GATEWAY_BASE_URL}/chat/completions",
            headers={
                "Authorization": f"Bearer {AI_GATEWAY_API_KEY}",
                "Content-Type": "application/json"
            },
            json=request.model_dump(),
            timeout=30.0
        )

        if response.status_code == 200:
            logger.info("AI Gateway query successful")
            return response.json()
        else:
            logger.error(f"AI Gateway error: {response.status_code} - {response.text}")
            raise HTTPException(
                status_code=response.status_code,
                detail=f"AI Gateway error: {response.text}"
            )
    except httpx.TimeoutException:
        logger.error("AI Gateway request timed out")
        raise HTTPException(status_code=504, detail="AI Gateway request timed out")
    except httpx.ConnectError:
        logger.error("Unable to connect to AI Gateway")
        raise HTTPException(status_code=502, detail="Unable to connect to AI Gateway")


# AI Feature: List available models
@app.get(
    "/ai/models",
    response_model=ModelsResponse,
    dependencies=[Depends(verify_integration_token), Depends(rate_limit_dependency)],
    tags=["AI Assistant"]
)
async def list_models():
    """
    List available models from Vercel AI Gateway
    """
    logger.info("Listing available AI models")

    if not AI_GATEWAY_API_KEY:
        return ModelsResponse(
            configured=False,
            message="AI Gateway not configured. Set AI_GATEWAY_API_KEY environment variable.",
            available_models=[]
        )

    try:
        response = await http_client.get(
            f"{AI_GATEWAY_BASE_URL}/models",
            headers={"Authorization": f"Bearer {AI_GATEWAY_API_KEY}"},
            timeout=10.0
        )

        if response.status_code == 200:
            return response.json()
        else:
            return ModelsResponse(
                configured=True,
                error=f"Failed to fetch models: {response.status_code}",
                available_models=[AI_GATEWAY_MODEL]
            )
    except Exception as e:
        logger.error(f"Failed to connect to AI Gateway: {str(e)}")
        return ModelsResponse(
            configured=True,
            error="Failed to connect to AI Gateway",
            available_models=[AI_GATEWAY_MODEL]
        )


# AI Feature 4: Operational Analytics - Doctor Workload
@app.get(
    "/analytics/workload",
    response_model=WorkloadResponse,
    dependencies=[Depends(verify_integration_token), Depends(rate_limit_dependency)],
    tags=["Analytics"]
)
async def doctor_workload_analytics():
    """
    AI Feature 4: Operational Analytics - Doctor Workload
    Returns synthetic workload data for demonstration
    """
    logger.info("Generating doctor workload analytics")

    return WorkloadResponse(
        metrics=WorkloadMetrics(
            total_doctors=50,
            average_daily_appointments=25,
            peak_hours=["10:00", "11:00", "15:00"],
            underbooked_doctors=12,
            overbooked_doctors=8
        ),
        recommendations=[
            "Consider redistributing appointments from overbooked to underbooked doctors",
            "Adjust scheduling patterns based on historical no-show rates",
            "Implement auto-scheduling for better workload balance"
        ]
    )


# Global exception handler
@app.exception_handler(Exception)
async def global_exception_handler(request: Request, exc: Exception):
    logger.error(f"Unhandled exception: {str(exc)}", exc_info=True)
    return JSONResponse(
        status_code=500,
        content={"detail": "Internal server error"}
    )


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(app, host="0.0.0.0", port=8000)
