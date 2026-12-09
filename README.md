# Nevora HospticalOS - Intelligent Healthcare & Hospital Management System

AI-Powered Healthcare Platform for Hospital Administration, Doctor Management, Patient Care, and Operational Analytics.

## Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                        CAREFLOW AI                               │
├─────────────────┬─────────────────────┬─────────────────────────┤
│  FRONTEND      │   BACKEND          │   AI SERVICE            │
│  (React 18)    │   (Spring Boot 3)  │   (FastAPI)             │
│  Vite          │   Java 21          │   Python 3.11           │
│  Tailwind CSS  │   PostgreSQL       │   Scikit-learn          │
│  Axios         │   Flyway           │   Vercel AI Gateway     │
└─────────────────┴─────────────────────┴─────────────────────────┘
```

## Technology Stack

| Layer | Technology |
|-------|------------|
| Frontend | React 18, Vite, Tailwind CSS, React Router |
| Backend | Spring Boot 3, Java 21, Spring Security, JPA/Hibernate |
| Database | PostgreSQL 16, Flyway Migrations |
| AI Service | FastAPI, Scikit-learn, Pandas, NumPy |
| Auth | JWT Token-based authentication |
| Containerization | Docker, Docker Compose |

## Project Structure

```
careflow-ai/
├── backend/                 # Spring Boot backend
│   ├── src/main/java/com/careflow/
│   │   ├── CareflowAiApplication.java
│   │   ├── config/           # Configuration classes
│   │   ├── controller/       # REST controllers
│   │   ├── dto/              # Data transfer objects
│   │   ├── entity/           # JPA entities
│   │   ├── exception/        # Exception handlers
│   │   ├── mapper/           # MapStruct mappers
│   │   ├── repository/       # JPA repositories
│   │   ├── security/         # JWT security
│   │   ├── service/          # Business logic
│   │   └── validation/       # Validation rules
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/     # Flyway migrations
│   └── pom.xml
├── frontend/                # React frontend
│   ├── src/
│   │   ├── components/       # Reusable components
│   │   ├── pages/            # Page components
│   │   ├── hooks/            # Custom hooks
│   │   ├── services/         # API services
│   │   └── styles/           # Global styles
│   ├── vite.config.ts
│   └── package.json
├── ai-service/              # FastAPI AI service
│   ├── app/
│   │   ├── main.py
│   │   └── models.py
│   ├── requirements.txt
│   └── Dockerfile
├── docker-compose.yml
└── README.md
```

## Quick Start

### Prerequisites
- Java 21
- Node.js 18+
- Python 3.11+
- Docker & Docker Compose
- PostgreSQL 16

### Setup

1. **Database**
```bash
docker-compose up postgres -d
```

2. **Backend**
```bash
cd backend
./mvnw spring-boot:run
```

3. **AI Service**
```bash
cd ai-service
pip install -r requirements.txt
uvicorn app.main:app --reload
```

4. **Frontend**
```bash
cd frontend
npm install
npm run dev
```

5. **Full Stack**
```bash
docker-compose up -d
```

## Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| DB_USERNAME | PostgreSQL username | careflow_user |
| DB_PASSWORD | PostgreSQL password | careflow_password |
| JWT_SECRET | JWT signing secret | (required) |
| AI_GATEWAY_API_KEY | Optional OpenAI-compatible provider key for assistant intent selection | (optional; local intent fallback works without it) |
| AI_INTEGRATION_TOKEN | Private Spring-to-FastAPI integration token (set the same value in both services) | (required) |

## API Documentation

The backend exposes REST APIs under `/api/v1/`:
- Authentication: `/api/v1/auth/*`
- Patients: `/api/v1/patients/*`
- Doctors: `/api/v1/doctors/*`
- Appointments: `/api/v1/appointments/*`
- Medical Records: `/api/v1/records/*`
- Prescriptions: `/api/v1/prescriptions/*`
- Billing: `/api/v1/billing/*`

The AI service exposes endpoints under `/`:
- Health: `/health`
- Predictions: `/predict/no-show`
- Forecasting: `/forecast/demand`
- Queries: `/ai/query`

The authenticated Spring endpoint `/api/v1/agent/chat` provides the centralized hospital assistant. See the [assistant architecture and setup guide](./docs/hospital-assistant.md).

## Default Roles

1. **ADMIN** - Full system access, reports, user management
2. **DOCTOR** - Patient records, prescriptions, appointments
3. **RECEPTIONIST** - Patient registration, appointment booking, billing
4. **PATIENT** - Personal profile, medical records, appointment history

## Security Compliance

- All passwords hashed with BCrypt
- JWT tokens with configurable expiry
- Role-based access control
- HTTPS enforced in production
- Input validation on all endpoints
- Audit logging for sensitive operations
- No real patient data used in development

## Deployment

```bash
docker-compose -f docker-compose.yml -f docker-compose.prod.yml up -d
```

## License

This is a student project for MCA (Master of Computer Applications).
